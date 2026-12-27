package com.thesis.backend.service.account;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.thesis.backend.dto.account.request.CreateAccountRequest;
import com.thesis.backend.dto.account.request.UpdateAccountRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.auth.AttemptLimiter;
import com.thesis.backend.service.seller.SellerService;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.encrypt.Encrypt;
import com.thesis.backend.shared.encrypt.SecretRules;
import com.thesis.backend.shared.exception.ApiException;

import lombok.RequiredArgsConstructor;

/**
 * QUẢN LÝ TÀI KHOẢN (D15) – chuyển từ service/account/AccountService của dự án gốc, QUY TẮC GIỮ NGUYÊN
 * (design/NGHIEP_VU.md mục 6). Chỗ khác chỉ là kỹ thuật (REFACTOR.md R05, R08, R09):
 *   - id tài khoản là UUID; đăng nhập bằng SỐ ĐIỆN THOẠI thay "username".
 *   - vai trò lưu bằng mã bit role_code -> đọc qua account.role(), ghi qua account.changeRole(...).
 *   - băm mật khẩu / PIN bằng Encrypt (BCrypt của bộ khung) thay cho PasswordEncoder.
 *
 * Quy tắc chính:
 *   1. OWNER / STAFF bắt buộc có PIN (để đổi người trên máy chung) và được TỰ TẠO người bán cùng tên.
 *   2. ADMIN không có PIN, không bán hàng (không có người bán).
 *   3. Không đổi vai trò từ / sang ADMIN (muốn thì tạo tài khoản mới).
 *   4. Không tự khoá chính mình; không khoá ADMIN cuối cùng (kẻo không ai quản trị được nữa).
 *   5. Đổi tên / khoá tài khoản -> đồng bộ tên / trạng thái của người bán tương ứng.
 *   6. Tự đổi mật khẩu / PIN phải nhập đúng mật khẩu hiện tại.
 *   7. (25/12/2026) Mật khẩu / PIN mới phải qua shared/encrypt/SecretRules (đủ dài, không quá dễ đoán).
 *   8. (25/12/2026) Đổi / đặt lại mật khẩu, PIN và khoá tài khoản -> tài khoản đó bị đăng xuất khỏi mọi máy.
 *   9. (25/12/2026) Mọi thay đổi đều ghi vào nhật ký thao tác (ActivityLogService). Không bao giờ ghi mật khẩu / PIN vào nhật ký.
 */
// @Service: đánh dấu đây là lớp nghiệp vụ, Spring tự tạo một đối tượng và "tiêm" vào nơi cần.
// @RequiredArgsConstructor (Lombok): sinh constructor nhận mọi trường "final" -> Spring truyền phụ thuộc vào đó.
@Service
@RequiredArgsConstructor
public class AccountService {

    // Quy ước bộ khung: trường được tiêm đặt tên bắt đầu bằng "_".
    private final AccountRepository _accountRepository;
    private final SellerService _sellerService;
    private final AttemptLimiter _limiter;
    private final ActivityLogService _activityLog;

    /** Luật cho ô "mật khẩu hiện tại": sai 5 lần thì khoá 5 phút. Chặn người mượn máy đang mở rồi ngồi dò để đổi mật khẩu của chủ. */
    private static final AttemptLimiter.Rule PASSWORD_CHECK = new AttemptLimiter.Rule("password_check", 5,
            Duration.ofHours(24), 5, "PASSWORD_CHECK_BLOCKED", ErrorMessage.PASSWORD_CHECK_BLOCKED);

    /**
     * Danh sách mọi tài khoản cho màn hình quản trị, cũ trước mới sau.
     *
     * @return danh sách (không chứa mật khẩu / PIN)
     */
    // @Transactional(readOnly = true): chạy trong một giao dịch chỉ đọc (nhẹ hơn, không ghi nhầm).
    @Transactional(readOnly = true)
    public List<AccountResponse> listAccounts() {
        // stream().map(...).toList(): đổi từng entity sang DTO rồi gom lại thành danh sách.
        // AccountResponse::from là "tham chiếu hàm" – viết gọn của a -> AccountResponse.from(a).
        return _accountRepository.findAllByOrderByCreatedAtAscPhoneAsc().stream().map(AccountResponse::from).toList();
    }

    /**
     * Tạo tài khoản mới.
     *
     * Ví dụ: createAccount({phone 0900000005, "Nhân viên B", STAFF, "meo muop 1970", PIN "2580"})
     *   -> tạo người bán "Nhân viên B" + tài khoản gắn với người bán đó.
     *
     * @param req dữ liệu đã kiểm tra định dạng (@Valid ở controller)
     * @return tài khoản vừa tạo
     * @throws ApiException 400 PHONE_TAKEN nếu SĐT đã có người dùng;
     *                      400 PASSWORD_WEAK / PIN_WEAK nếu mật khẩu / PIN quá ngắn hoặc quá dễ đoán;
     *                      400 PIN_REQUIRED nếu OWNER / STAFF không có PIN;
     *                      400 SELLER_NAME_TAKEN (từ SellerService) nếu tên trùng người bán đã có
     */
    @Transactional
    public AccountResponse createAccount(CreateAccountRequest req) {
        // Bước 1: SĐT không được trùng (cột phone có UNIQUE, nhưng báo lỗi dễ hiểu trước khi chạm CSDL).
        if (_accountRepository.existsByPhone(req.phone())) {
            throw ApiException.badRequest("PHONE_TAKEN", String.format(ErrorMessage.ACCOUNT_PHONE_TAKEN, req.phone()));
        }
        SecretRules.requireGoodPassword(req.password(), req.phone());   // mật khẩu đủ dài, không quá dễ đoán
        String displayName = req.displayName().trim();

        // Bước 2: dựng entity. Account.builder() do @Builder (Lombok) sinh ra: gọi lần lượt từng trường rồi build().
        Account account = Account.builder()
                .phone(req.phone())
                .displayName(displayName)
                .roleCode(req.role().code())          // OWNER -> "010" (entity/account/Role)
                .pwHashed(Encrypt.encode(req.password()))
                .isActive(true)
                .build();

        // Bước 3: OWNER / STAFF -> bắt buộc PIN + tự tạo người bán cùng tên (quy tắc 1).
        if (req.role() != Role.ADMIN) {
            // StringUtils.hasText: khác null và có ít nhất một ký tự không phải khoảng trắng.
            if (!StringUtils.hasText(req.pin())) {
                throw ApiException.badRequest("PIN_REQUIRED", ErrorMessage.ACCOUNT_PIN_REQUIRED);
            }
            SecretRules.requireGoodPin(req.pin());
            account.setPinHashed(Encrypt.encode(req.pin()));
            account.setSellerId(_sellerService.createSeller(displayName));
        }
        // ADMIN: không PIN, không người bán (quy tắc 2) – req.pin() bị bỏ qua.

        // Bước 4: lưu. save() trả về entity đã có id (UUID do Hibernate sinh). Ghi nhật ký rồi trả kết quả.
        Account saved = _accountRepository.save(account);
        log(ActivityAction.ACCOUNT_CREATE, saved, "SĐT " + saved.getPhone() + ", vai trò " + roleName(req.role()));
        return AccountResponse.from(saved);
    }

    /**
     * Sửa tài khoản: đổi tên, vai trò (OWNER <-> STAFF), khoá / mở khoá.
     *
     * Ví dụ: updateAccount(idNhanVien, {active: false}, idAdmin) -> khoá nhân viên + khoá người bán tương ứng.
     *
     * @param id             tài khoản cần sửa
     * @param req            trường nào null thì giữ nguyên
     * @param currentAdminId id ADMIN đang thao tác (để chặn tự khoá mình)
     * @return tài khoản sau khi sửa
     * @throws ApiException 404 nếu không có tài khoản; 400 ROLE_CHANGE_NOT_ALLOWED / CANNOT_DEACTIVATE_SELF / LAST_ADMIN
     */
    @Transactional
    public AccountResponse updateAccount(UUID id, UpdateAccountRequest req, UUID currentAdminId) {
        Account account = findAccount(id);
        Role currentRole = account.role();
        List<String> changes = new ArrayList<>();   // gom các thay đổi thành câu để ghi nhật ký ở bước 5

        // Bước 1: đổi vai trò – chỉ OWNER <-> STAFF (quy tắc 3).
        if (req.role() != null && req.role() != currentRole) {
            if (req.role() == Role.ADMIN || currentRole == Role.ADMIN) {
                throw ApiException.badRequest("ROLE_CHANGE_NOT_ALLOWED", ErrorMessage.ACCOUNT_ROLE_CHANGE_NOT_ALLOWED);
            }
            account.changeRole(req.role());
            changes.add("vai trò " + roleName(currentRole) + " → " + roleName(req.role()));
        }

        // Bước 2: khoá / mở khoá (quy tắc 4). req.active() là Boolean (có thể null) nên kiểm tra null trước;
        // sau đó Java tự "mở hộp" (unboxing) Boolean -> boolean để so sánh với account.active().
        if (req.active() != null && req.active() != account.active()) {
            if (!req.active()) {
                if (account.getId().equals(currentAdminId)) {
                    throw ApiException.badRequest("CANNOT_DEACTIVATE_SELF", ErrorMessage.ACCOUNT_CANNOT_DEACTIVATE_SELF);
                }
                if (currentRole == Role.ADMIN
                        && _accountRepository.countByRoleCodeAndIsActiveTrue(Role.ADMIN.code()) <= 1) {
                    throw ApiException.badRequest("LAST_ADMIN", ErrorMessage.ACCOUNT_LAST_ADMIN);
                }
            }
            account.setIsActive(req.active());
            if (!req.active()) {
                account.revokeSessions();   // khoá -> đăng xuất khỏi mọi máy; sau này mở khoá thì phiên cũ cũng không dùng lại được
            }
            changes.add(req.active() ? "mở khoá" : "khoá tài khoản");
        }

        // Bước 3: đổi tên hiển thị (bỏ khoảng trắng thừa hai đầu).
        if (StringUtils.hasText(req.displayName()) && !req.displayName().trim().equals(account.getDisplayName())) {
            changes.add("tên \"" + account.getDisplayName() + "\" → \"" + req.displayName().trim() + "\"");
            account.setDisplayName(req.displayName().trim());
        }

        // Bước 4: đồng bộ sang người bán (quy tắc 5). Truyền null = không đổi phần đó.
        if (account.getSellerId() != null) {
            _sellerService.updateSeller(account.getSellerId(),
                    StringUtils.hasText(req.displayName()) ? account.getDisplayName() : null, req.active());
        }

        // Bước 5: ghi nhật ký nếu có thay đổi thật. String.join(", ", ...): nối các câu bằng dấu phẩy.
        if (!changes.isEmpty()) {
            log(ActivityAction.ACCOUNT_UPDATE, account, String.join(", ", changes));
        }
        // Không cần gọi save(): entity đang được Hibernate theo dõi trong giao dịch, tự UPDATE khi kết thúc.
        return AccountResponse.from(account);
    }

    /**
     * ADMIN đặt lại mật khẩu cho người quên mật khẩu. Người đó bị đăng xuất khỏi mọi máy.
     *
     * @return tài khoản vừa đặt lại (controller cần SĐT để bỏ khoá đăng nhập)
     * @throws ApiException 404 nếu không có tài khoản; 400 PASSWORD_WEAK
     */
    @Transactional
    public AccountResponse resetPassword(UUID id, String newPassword) {
        Account account = findAccount(id);
        SecretRules.requireGoodPassword(newPassword, account.getPhone());
        account.setPwHashed(Encrypt.encode(newPassword));
        account.revokeSessions();
        log(ActivityAction.PASSWORD_RESET, account, null);
        return AccountResponse.from(account);
    }

    /**
     * ADMIN đặt lại PIN cho người quên PIN. Người đó bị đăng xuất khỏi mọi máy.
     *
     * @throws ApiException 404 nếu không có tài khoản; 400 PIN_NOT_ALLOWED nếu là ADMIN; 400 PIN_WEAK
     */
    @Transactional
    public void resetPin(UUID id, String newPin) {
        Account account = findAccount(id);
        requirePinAllowed(account);
        SecretRules.requireGoodPin(newPin);
        account.setPinHashed(Encrypt.encode(newPin));
        account.revokeSessions();
        log(ActivityAction.PIN_RESET, account, null);
    }

    /**
     * Người dùng tự đổi mật khẩu (quy tắc 6). Mọi máy bị đăng xuất; máy đang dùng được AuthController mở lại phiên ngay sau đó.
     *
     * @throws ApiException 400 WRONG_PASSWORD nếu mật khẩu hiện tại sai; 400 PASSWORD_WEAK;
     *                      429 PASSWORD_CHECK_BLOCKED nếu nhập sai mật khẩu hiện tại 5 lần
     */
    @Transactional
    public void changeOwnPassword(UUID accountId, String currentPassword, String newPassword) {
        Account account = findAccount(accountId);
        requireCurrentPassword(account, currentPassword);
        SecretRules.requireGoodPassword(newPassword, account.getPhone());
        if (newPassword.equals(currentPassword)) {
            throw ApiException.badRequest("PASSWORD_WEAK", "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        account.setPwHashed(Encrypt.encode(newPassword));
        account.revokeSessions();
        log(ActivityAction.PASSWORD_CHANGE, account, null);
    }

    /**
     * Người dùng tự đổi PIN (quy tắc 6). ADMIN không dùng PIN.
     * Đổi PIN cũng đăng xuất mọi máy: nếu lộ PIN thì người biết PIN có thể đang mở sẵn tài khoản này ở một máy khác.
     *
     * @throws ApiException 400 PIN_NOT_ALLOWED (ADMIN), WRONG_PASSWORD, PIN_WEAK; 429 PASSWORD_CHECK_BLOCKED
     */
    @Transactional
    public void changeOwnPin(UUID accountId, String currentPassword, String newPin) {
        Account account = findAccount(accountId);
        requirePinAllowed(account);
        requireCurrentPassword(account, currentPassword);
        SecretRules.requireGoodPin(newPin);
        account.setPinHashed(Encrypt.encode(newPin));
        account.revokeSessions();
        log(ActivityAction.PIN_CHANGE, account, null);
    }

    // ===================== hàm phụ =====================

    /** Tìm tài khoản theo id, không có thì 404 ("Tài khoản không tồn tại: <id>" – như bản gốc). */
    private Account findAccount(UUID id) {
        // orElseThrow: Optional rỗng thì ném lỗi do hàm lambda () -> ... tạo ra.
        return _accountRepository.findById(id).orElseThrow(() -> ApiException.notFound("Tài khoản", id));
    }

    /** Mật khẩu hiện tại phải đúng (so với bản băm trong CSDL). Sai 5 lần liên tiếp thì khoá 5 phút. */
    private void requireCurrentPassword(Account account, String currentPassword) {
        AttemptLimiter.Counter counter = new AttemptLimiter.Counter(PASSWORD_CHECK, account.getId().toString());
        _limiter.begin(counter);
        if (!Encrypt.matches(currentPassword, account.getPwHashed())) {
            _limiter.failed(counter);
            throw ApiException.badRequest("WRONG_PASSWORD", ErrorMessage.ACCOUNT_WRONG_PASSWORD);
        }
        _limiter.clear(counter);
    }

    /** Ghi một dòng nhật ký về tài khoản. Người làm = người đang đăng nhập, ActivityLogService tự lấy. */
    private void log(ActivityAction action, Account account, String detail) {
        _activityLog.record(action, ActivityLogService.REF_ACCOUNT, account.getId(), account.getDisplayName(), detail);
    }

    /** Tên tiếng Việt của vai trò để ghi vào nhật ký. */
    private static String roleName(Role role) {
        // switch dạng mũi tên (Java 14+): mỗi trường hợp trả về một giá trị.
        return switch (role) {
            case ADMIN -> "Quản trị";
            case OWNER -> "Chủ";
            case STAFF -> "Nhân viên";
        };
    }

    /** ADMIN không dùng PIN (quy tắc 2). */
    private static void requirePinAllowed(Account account) {
        if (account.role() == Role.ADMIN) {
            throw ApiException.badRequest("PIN_NOT_ALLOWED", ErrorMessage.ACCOUNT_PIN_NOT_ALLOWED);
        }
    }
}
