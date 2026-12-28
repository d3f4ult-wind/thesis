package com.thesis.backend.service.history;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.history.ActionHistory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.history.ActionHistoryMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.history.ActionHistoryRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.account.AdminService.AdminServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

/**
 * NHẬT KÝ THAO TÁC: thiếu tiền, lệch kho, đổi giá thì mở ra là biết ai làm, lúc nào, từ bao nhiêu thành bao nhiêu.
 *
 * Luật:
 *   - Chỉ có thêm và xem. Không có hàm sửa hay xoá, database cũng chặn. Xoá được thì nhật ký không còn giá trị gì.
 *   - Ghi trong CÙNG gói lệnh với việc chính: thu nợ hỏng thì không có dòng "đã thu nợ".
 *   - Chủ xem nhật ký của cửa hàng mình. Quản trị viên chỉ xem việc về tài khoản và cửa hàng, không thấy tiền nong.
 */
@Service
@RequiredArgsConstructor
public class ActionHistoryService {
    private final ActionHistoryRepository _actionHistoryRepository;
    private final AccountRepository _accountRepository;
    private final ShopRepository _shopRepository;
    private final ActionHistoryMapper _actionHistoryMapper;

    /** Nhật ký của một cửa hàng, chỉ chủ xem. Lọc theo reference_id thì ra lịch sử của riêng một đơn hàng. */
    @Transactional(readOnly = true)
    public PagedResponse<ActionHistoryResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return ActionHistoryServiceExtension.search(_actionHistoryRepository, _actionHistoryMapper, request,
                (root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
    }

    /** Nhật ký về tài khoản và cửa hàng, cho quản trị viên. */
    @Transactional(readOnly = true)
    public PagedResponse<ActionHistoryResponse> searchAdmin(UserHeader user, TableFilterRequest request) {
        AdminServiceExtension.checkAdmin(user);

        return ActionHistoryServiceExtension.search(_actionHistoryRepository, _actionHistoryMapper, request,
                (root, query, cb) -> root.get("type").in(List.of(ETypeReference.ACCOUNT, ETypeReference.SHOP)));
    }

    /**
     * Ghi một dòng nhật ký cho việc người dùng vừa làm.
     *
     * @param shop        cửa hàng liên quan; việc về tài khoản thì truyền null
     * @param referenceId đơn hàng, sản phẩm, phiếu nhập hoặc tài khoản mà dòng này nói tới
     * @param action      tên việc, lấy từ ActionMessage
     * @param detail      chi tiết "từ ... thành ...". KHÔNG được đưa mật khẩu hay mã PIN vào đây
     */
    @Transactional
    public void create(UserHeader user, Shop shop, ETypeReference type, UUID referenceId, String action,
            String detail) {
        create(UUID.fromString(user.getId()), shop, type, referenceId, action, detail);
    }

    /** Giống hàm trên, dùng khi chưa ai đăng nhập, ví dụ ghi "tài khoản này vừa bị chặn vì gõ sai mật khẩu". */
    @Transactional
    public void create(UUID accountId, Shop shop, ETypeReference type, UUID referenceId, String action,
            String detail) {
        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ErrorMessage.AUTH_UNAUTHORIZED));
        _actionHistoryRepository.save(ActionHistory.builder()
                .shop(shop)
                .account(account)
                .accountName(account.getName())
                .type(type)
                .referenceId(referenceId)
                .action(action)
                .detail(detail)
                .build());
    }

    public static class ActionHistoryServiceExtension {
        private ActionHistoryServiceExtension() {
        }

        public static PagedResponse<ActionHistoryResponse> search(ActionHistoryRepository actionHistoryRepository,
                ActionHistoryMapper actionHistoryMapper, TableFilterRequest request,
                Specification<ActionHistory> scope) {
            Specification<ActionHistory> filter = SpecificationBuilder.build(request,
                    ActionHistoryFilterConfig.CONFIG);
            Pageable pageable = SpecificationBuilder.toPageable(request, ActionHistoryFilterConfig.CONFIG);
            Page<ActionHistory> page = actionHistoryRepository.findAll(filter.and(scope), pageable);
            return PagedResponse.of(page, actionHistoryMapper::toResponses);
        }

        /** Ghép thông tin trước và sau khi sửa. Giao diện tách hai phần này ra để hiện cạnh nhau. */
        public static String toUpdateDetail(String oldInfo, String newInfo) {
            return "Thông tin cũ:\n" + oldInfo + "\n\nThông tin mới:\n" + newInfo;
        }
    }
}
