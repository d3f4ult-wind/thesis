package com.thesis.backend.service.account;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.request.AccountCreateRequest;
import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.mapper.account.AccountMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.auth.AuthService;
import com.thesis.backend.service.auth.EncryptService;
import com.thesis.backend.service.auth.SecretRules;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

/**
 * QUẢN LÝ TÀI KHOẢN, chỉ quản trị viên dùng được.
 *
 * Nghỉ việc thì KHOÁ chứ không xoá, vì đơn cũ vẫn phải ghi đúng tên người bán.
 * Khoá, đặt lại mật khẩu hoặc PIN đều có hiệu lực ngay: mọi máy đang đăng nhập tài khoản đó bị thoát.
 */
@Service
@RequiredArgsConstructor
public class AdminService {
    private final AccountRepository _accountRepository;
    private final AccountMapper _accountMapper;
    private final AuthService _authService;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<AccountResponse> search(UserHeader user, TableFilterRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Specification<Account> specification = SpecificationBuilder.build(request, AccountFilterConfig.CONFIG);
        Pageable pageable = SpecificationBuilder.toPageable(request, AccountFilterConfig.CONFIG);
        Page<Account> page = _accountRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _accountMapper::toResponses);
    }

    /**
     * Tạo tài khoản. Tạo xong phải gán người đó vào cửa hàng thì họ mới làm việc được.
     *
     * @throws ResponseStatusException 400 mật khẩu hoặc PIN dễ đoán, người bán thiếu PIN; 409 trùng số điện thoại
     */
    @Transactional
    public AccountResponse create(UserHeader user, AccountCreateRequest request) {
        AdminServiceExtension.checkAdmin(user);

        String phone = request.getPhone().trim();
        boolean isAdmin = Boolean.TRUE.equals(request.getIsAdmin());
        SecretRules.checkPassword(request.getPassword(), phone);
        if (isAdmin && request.getPin() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PIN_NOT_ALLOWED);
        }
        if (!isAdmin && request.getPin() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_EMPTY_PIN);
        }
        if (_accountRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        Account account = AdminServiceExtension.save(_accountRepository, Account.builder()
                .name(request.getName().trim())
                .phone(phone)
                .pwHashed(EncryptService.encode(request.getPassword()))
                .pinHashed(AdminServiceExtension.encodePin(request.getPin()))
                .isAdmin(isAdmin)
                .isActive(request.getIsActive() == null || request.getIsActive())
                .build());
        _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, account.getId(),
                ActionMessage.ACCOUNT_CREATE, AdminServiceExtension.toHistoryInfo(account));

        return _accountMapper.toResponse(account);
    }

    /** Sửa tên, số điện thoại, hoặc đặt lại mật khẩu và PIN cho người khác. */
    @Transactional
    public AccountResponse update(UserHeader user, UUID accountId, AccountUpdateRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Account account = AdminServiceExtension.getAccount(_accountRepository, accountId);
        String phone = request.getPhone().trim();
        boolean isSelf = accountId.toString().equals(user.getId());
        boolean isPhoneChanged = !phone.equals(account.getPhone());
        String oldInfo = AdminServiceExtension.toHistoryInfo(account);

        if (isSelf && request.getPassword() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    ErrorMessage.ACCOUNT_CANNOT_RESET_SELF_PASSWORD);
        }
        if (isPhoneChanged && _accountRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        account.setName(request.getName().trim());
        account.setPhone(phone);
        List<String> resets = new ArrayList<>();
        if (request.getPassword() != null) {
            SecretRules.checkPassword(request.getPassword(), phone);
            account.setPwHashed(EncryptService.encode(request.getPassword()));
            resets.add(ActionMessage.ACCOUNT_RESET_PASSWORD);
        }
        if (request.getPin() != null) {
            if (Boolean.TRUE.equals(account.getIsAdmin())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AUTH_PIN_NOT_ALLOWED);
            }
            account.setPinHashed(AdminServiceExtension.encodePin(request.getPin()));
            resets.add(ActionMessage.ACCOUNT_RESET_PIN);
        }
        account = AdminServiceExtension.save(_accountRepository, account);

        String newInfo = AdminServiceExtension.toHistoryInfo(account);
        if (!oldInfo.equals(newInfo)) {
            _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, accountId, ActionMessage.ACCOUNT_UPDATE,
                    ActionHistoryService.ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }
        for (String reset : resets) {
            _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, accountId, reset, newInfo);
        }

        if (!resets.isEmpty()) {
            _authService.revokeTokens(accountId);
            _authService.clearAttempts(account);
        } else if (!oldInfo.equals(newInfo)) {
            // Tên và số điện thoại nằm trong vé, nên thu vé cũ để lần gọi sau nhận vé mang tên mới
            _authService.revokeAccessTokens(accountId);
        }

        return _accountMapper.toResponse(account);
    }

    /** Khoá hoặc mở khoá. Không tự khoá mình được, nên lúc nào cũng còn ít nhất một quản trị viên vào được. */
    @Transactional
    public boolean updateActive(UserHeader user, UUID accountId, AccountUpdateActiveRequest request) {
        AdminServiceExtension.checkAdmin(user);

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }

        Account account = AdminServiceExtension.getAccount(_accountRepository, accountId);
        if (!account.getIsActive().equals(request.getIsActive())) {
            account.setIsActive(request.getIsActive());
            _accountRepository.saveAndFlush(account);
            _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, accountId,
                    request.getIsActive() ? ActionMessage.ACCOUNT_UNLOCK : ActionMessage.ACCOUNT_LOCK,
                    AdminServiceExtension.toHistoryInfo(account));
        }
        if (!Boolean.TRUE.equals(request.getIsActive())) {
            _authService.revokeTokens(accountId);
        }

        return true;
    }

    /**
     * Xoá tài khoản tạo nhầm. Tài khoản đã bán hàng hoặc đã có tên trong nhật ký thì không xoá được, chỉ khoá được.
     *
     * @throws ResponseStatusException 409 khi tài khoản đã được dùng
     */
    @Transactional
    public boolean delete(UserHeader user, UUID accountId) {
        AdminServiceExtension.checkAdmin(user);

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_DELETE_SELF);
        }

        Account account = AdminServiceExtension.getAccount(_accountRepository, accountId);
        try {
            _accountRepository.delete(account);
            // flush = gửi câu DELETE đi ngay, để nếu database từ chối thì bắt được lỗi ở đây
            _accountRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_IN_USE);
        }
        _actionHistoryService.create(user, null, ETypeReference.ACCOUNT, accountId, ActionMessage.ACCOUNT_DELETE,
                AdminServiceExtension.toHistoryInfo(account));
        _authService.revokeTokens(accountId);

        return true;
    }

    public static class AdminServiceExtension {
        private AdminServiceExtension() {
        }

        public static void checkAdmin(UserHeader user) {
            if (!Boolean.TRUE.equals(user.getIsAdmin())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
            }
        }

        public static Account getAccount(AccountRepository accountRepository, UUID accountId) {
            return accountRepository.findById(accountId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.ACCOUNT_NOT_FOUND));
        }

        /** Lưu ngay, và đổi lỗi trùng số điện thoại của database thành câu báo dễ hiểu. */
        public static Account save(AccountRepository accountRepository, Account account) {
            try {
                return accountRepository.saveAndFlush(account);
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
            }
        }

        public static String encodePin(String pin) {
            if (pin == null) {
                return null;
            }
            SecretRules.checkPin(pin);
            return EncryptService.encode(pin);
        }

        /** Nội dung ghi vào nhật ký. Không có mật khẩu và PIN, kể cả bản băm. */
        public static String toHistoryInfo(Account account) {
            return String.join("\n",
                    "Tên: " + account.getName(),
                    "Số điện thoại: " + account.getPhone(),
                    "Loại: " + (account.getIsAdmin() ? "Quản trị viên" : "Người bán"),
                    "Trạng thái: " + (account.getIsActive() ? "đang hoạt động" : "đã khóa"));
        }
    }
}
