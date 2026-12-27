package com.thesis.backend.service.activity;

import com.thesis.backend.dto.activity.response.ActivityResponse;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.activity.ActivityLog;
import com.thesis.backend.repository.activity.ActivityLogRepository;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.util.ClientIp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * NHẬT KÝ THAO TÁC (25/12/2026): ghi lại AI – LÚC NÀO – LÀM GÌ với tiền, kho và tài khoản.
 *
 * Tại sao cần? Nhà dùng chung một máy, nhiều người cùng thu tiền. Khi số tiền của một đơn bị sai thì phải biết ai đã bấm,
 * bấm lúc nào, từ bao nhiêu thành bao nhiêu.
 *
 * Hai cách ghi:
 *   - record(...)         : ghi CHUNG transaction với việc chính. Việc chính bị huỷ (rollback) thì dòng nhật ký cũng mất theo,
 *                           nên không bao giờ có "nhật ký nói đã thu tiền mà đơn thì chưa thu".
 *   - recordSecurity(...) : ghi ở transaction RIÊNG, dùng cho lúc bị khoá vì sai mật khẩu / PIN. Lúc đó hàm chính sắp ném lỗi,
 *                           nếu ghi chung thì dòng nhật ký bị huỷ theo và sẽ không còn dấu vết.
 *
 * Ai gọi: OrderService, InventoryService, CatalogService, AccountService, AuthService (ghi); ActivityController (đọc).
 */
@Service
@RequiredArgsConstructor
public class ActivityLogService {

    // Loại đối tượng ghi ở cột ref_type. Đặt hằng ở một chỗ để nơi ghi và nơi đọc không gõ lệch nhau.
    public static final String REF_ORDER = "SALES_ORDER";
    public static final String REF_RECEIPT = "STOCK_RECEIPT";
    public static final String REF_PRODUCT = "PRODUCT";
    public static final String REF_ACCOUNT = "ACCOUNT";

    /** Số dòng tối đa trả về mỗi lần xem. */
    private static final int MAX_ROWS = 200;

    private final ActivityLogRepository _repository;

    /**
     * Ghi một việc vừa làm, chung transaction với việc đó. Người làm = người đang đăng nhập.
     *
     * Ví dụ: record(PAYMENT_COLLECT, REF_ORDER, 146L, "HD261225-00146", "Khách đã trả 200.000 đ → 300.000 đ")
     *
     * @param refId    id của đối tượng (số hoặc UUID), hàm tự đổi sang chữ; null nếu không gắn với đối tượng nào
     * @param refLabel tên cho người đọc: mã đơn, tên sản phẩm…
     * @param detail   chi tiết; dài quá 500 ký tự thì cắt bớt
     */
    // Propagation mặc định là REQUIRED: người gọi đang có transaction thì dùng chung, chưa có thì mở mới.
    @Transactional
    public void record(ActivityAction action, String refType, Object refId, String refLabel, String detail) {
        UserHeader me = currentUser();
        save(action, me == null ? null : me.accountId(), me == null ? "(hệ thống)" : me.getDisplayName(),
                refType, refId, refLabel, detail);
    }

    /**
     * Ghi một sự kiện bảo mật ở transaction RIÊNG (xem giải thích ở đầu lớp).
     *
     * @param accountId tài khoản liên quan, null nếu không có tài khoản nào khớp
     * @param name      tên hiện trong nhật ký, ví dụ "SĐT 0900000002"
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurity(ActivityAction action, UUID accountId, String name, String detail) {
        UserHeader me = currentUser();
        save(action, me == null ? null : me.accountId(), me == null ? "(chưa đăng nhập)" : me.getDisplayName(),
                REF_ACCOUNT, accountId, name, detail);
    }

    /**
     * Xem nhật ký theo khoảng ngày (tính cả hai ngày đầu cuối), tối đa 200 dòng mới nhất.
     *
     * @param from         null = 7 ngày gần nhất
     * @param to           null = hôm nay
     * @param accountsOnly true = chỉ các việc về tài khoản / đăng nhập (dành cho ADMIN, không cho thấy chuyện mua bán)
     * @throws ApiException INVALID_RANGE (400) – ngày kết thúc trước ngày bắt đầu
     */
    @Transactional(readOnly = true)
    public List<ActivityResponse> list(LocalDate from, LocalDate to, boolean accountsOnly) {
        // Bước 1: khoảng ngày mặc định và kiểm tra.
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(7);
        if (end.isBefore(start)) {
            throw ApiException.badRequest("INVALID_RANGE", "Ngày kết thúc không được trước ngày bắt đầu");
        }
        // Bước 2: chọn các loại việc được phép xem. ActivityAction.values() = mảng mọi hằng của enum.
        List<ActivityAction> actions = Arrays.stream(ActivityAction.values())
                .filter(a -> !accountsOnly || a.group() == ActivityAction.Group.ACCOUNT).toList();
        // Bước 3: đọc CSDL. plusDays(1).atStartOfDay() = 0 giờ ngày hôm sau, để lấy trọn ngày cuối.
        return _repository.findByActionInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByIdDesc(
                        actions, start.atStartOfDay(), end.plusDays(1).atStartOfDay(), Limit.of(MAX_ROWS))
                .stream().map(ActivityResponse::from).toList();
    }

    /** Lịch sử thao tác của MỘT đơn hàng, cũ trước mới sau (hiện trong chi tiết đơn, chỉ CHỦ xem). */
    @Transactional(readOnly = true)
    public List<ActivityResponse> ofOrder(Long orderId) {
        return _repository.findByRefTypeAndRefIdOrderByIdAsc(REF_ORDER, String.valueOf(orderId), Limit.of(MAX_ROWS))
                .stream().map(ActivityResponse::from).toList();
    }

    // ------------------------------------------------------------------ hàm phụ

    private void save(ActivityAction action, UUID accountId, String actorName,
                      String refType, Object refId, String refLabel, String detail) {
        ActivityLog a = new ActivityLog();
        a.setCreatedAt(LocalDateTime.now());
        a.setAccountId(accountId);
        a.setActorName(cut(actorName, 50));
        a.setAction(action);
        a.setRefType(refType);
        a.setRefId(refId == null ? null : refId.toString());
        a.setRefLabel(cut(refLabel, 200));
        a.setDetail(cut(detail, 500));
        a.setIpAddress(ClientIp.current());
        _repository.save(a);
    }

    /** Người đang đăng nhập (middleware/JwtAuthFilter đã đặt vào SecurityContext); chưa đăng nhập -> null. */
    private static UserHeader currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        // "instanceof UserHeader me": vừa kiểm tra đúng kiểu, vừa gán vào biến me.
        return auth != null && auth.getPrincipal() instanceof UserHeader me ? me : null;
    }

    /** Cắt chuỗi cho vừa cột CSDL. */
    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
