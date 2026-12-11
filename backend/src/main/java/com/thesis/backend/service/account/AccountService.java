package com.thesis.backend.service.account;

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
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.seller.SellerService;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.encrypt.Encrypt;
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
 */
// @Service: đánh dấu đây là lớp nghiệp vụ, Spring tự tạo một đối tượng và "tiêm" vào nơi cần.
// @RequiredArgsConstructor (Lombok): sinh constructor nhận mọi trường "final" -> Spring truyền phụ thuộc vào đó.
@Service
@RequiredArgsConstructor
public class AccountService {

    // Quy ước bộ khung: trường được tiêm đặt tên bắt đầu bằng "_".
    private final AccountRepository _accountRepository;
    private final SellerService _sellerService;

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
     * Ví dụ: createAccount({phone 0900000005, "Nhân viên B", STAFF, "nhanvienb", PIN "5555"})
     *   -> tạo người bán "Nhân viên B" + tài khoản gắn với người bán đó.
     *
     * @param req dữ liệu đã kiểm tra định dạng (@Valid ở controller)
     * @return tài khoản vừa tạo
     * @throws ApiException 400 PHONE_TAKEN nếu SĐT đã có người dùng;
     *                      400 PIN_REQUIRED nếu OWNER / STAFF không có PIN;
     *                      400 DUPLICATE_SELLER (từ SellerService) nếu tên trùng người bán đã có
     */
    @Transactional
    public AccountResponse createAccount(CreateAccountRequest req) {
        // Bước 1: SĐT không được trùng (cột phone có UNIQUE, nhưng báo lỗi dễ hiểu trước khi chạm CSDL).
        if (_accountRepository.existsByPhone(req.phone())) {
            throw ApiException.badRequest("PHONE_TAKEN", String.format(ErrorMessage.ACCOUNT_PHONE_TAKEN, req.phone()));
        }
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
            account.setPinHashed(Encrypt.encode(req.pin()));
            account.setSellerId(_sellerService.createSeller(displayName));
        }
        // ADMIN: không PIN, không người bán (quy tắc 2) – req.pin() bị bỏ qua.

        // Bước 4: lưu. save() trả về entity đã có id (UUID do Hibernate sinh).
        return AccountResponse.from(_accountRepository.save(account));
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

        // Bước 1: đổi vai trò – chỉ OWNER <-> STAFF (quy tắc 3).
        if (req.role() != null && req.role() != currentRole) {
            if (req.role() == Role.ADMIN || currentRole == Role.ADMIN) {
                throw ApiException.badRequest("ROLE_CHANGE_NOT_ALLOWED", ErrorMessage.ACCOUNT_ROLE_CHANGE_NOT_ALLOWED);
            }
            account.changeRole(req.role());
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
        }

        // Bước 3: đổi tên hiển thị (bỏ khoảng trắng thừa hai đầu).
        if (StringUtils.hasText(req.displayName())) {
            account.setDisplayName(req.displayName().trim());
        }

        // Bước 4: đồng bộ sang người bán (quy tắc 5). Truyền null = không đổi phần đó.
        if (account.getSellerId() != null) {
            _sellerService.updateSeller(account.getSellerId(),
                    StringUtils.hasText(req.displayName()) ? account.getDisplayName() : null, req.active());
        }

        // Không cần gọi save(): entity đang được Hibernate theo dõi trong giao dịch, tự UPDATE khi kết thúc.
        return AccountResponse.from(account);
    }

    /**
     * ADMIN đặt lại mật khẩu cho người quên mật khẩu.
     *
     * @throws ApiException 404 nếu không có tài khoản
     */
    @Transactional
    public void resetPassword(UUID id, String newPassword) {
        findAccount(id).setPwHashed(Encrypt.encode(newPassword));
    }

    /**
     * ADMIN đặt lại PIN cho người quên PIN.
     *
     * @throws ApiException 404 nếu không có tài khoản; 400 PIN_NOT_ALLOWED nếu là ADMIN
     */
    @Transactional
    public void resetPin(UUID id, String newPin) {
        Account account = findAccount(id);
        requirePinAllowed(account);
        account.setPinHashed(Encrypt.encode(newPin));
    }

    /**
     * Người dùng tự đổi mật khẩu (quy tắc 6).
     *
     * @throws ApiException 400 WRONG_PASSWORD nếu mật khẩu hiện tại sai
     */
    @Transactional
    public void changeOwnPassword(UUID accountId, String currentPassword, String newPassword) {
        Account account = findAccount(accountId);
        requireCurrentPassword(account, currentPassword);
        account.setPwHashed(Encrypt.encode(newPassword));
    }

    /**
     * Người dùng tự đổi PIN (quy tắc 6). ADMIN không dùng PIN.
     *
     * @throws ApiException 400 PIN_NOT_ALLOWED (ADMIN) hoặc WRONG_PASSWORD
     */
    @Transactional
    public void changeOwnPin(UUID accountId, String currentPassword, String newPin) {
        Account account = findAccount(accountId);
        requirePinAllowed(account);
        requireCurrentPassword(account, currentPassword);
        account.setPinHashed(Encrypt.encode(newPin));
    }

    // ===================== hàm phụ =====================

    /** Tìm tài khoản theo id, không có thì 404 ("Tài khoản không tồn tại: <id>" – như bản gốc). */
    private Account findAccount(UUID id) {
        // orElseThrow: Optional rỗng thì ném lỗi do hàm lambda () -> ... tạo ra.
        return _accountRepository.findById(id).orElseThrow(() -> ApiException.notFound("Tài khoản", id));
    }

    /** Mật khẩu hiện tại phải đúng (so với bản băm trong CSDL). */
    private static void requireCurrentPassword(Account account, String currentPassword) {
        if (!Encrypt.matches(currentPassword, account.getPwHashed())) {
            throw ApiException.badRequest("WRONG_PASSWORD", ErrorMessage.ACCOUNT_WRONG_PASSWORD);
        }
    }

    /** ADMIN không dùng PIN (quy tắc 2). */
    private static void requirePinAllowed(Account account) {
        if (account.role() == Role.ADMIN) {
            throw ApiException.badRequest("PIN_NOT_ALLOWED", ErrorMessage.ACCOUNT_PIN_NOT_ALLOWED);
        }
    }
}
