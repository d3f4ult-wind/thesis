package com.thesis.backend.service.account;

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
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final AccountRepository _accountRepository;
    private final AccountMapper _accountMapper;
    private final AuthService _authService;

    public boolean updateActive(UserHeader user, UUID accountId, AccountUpdateActiveRequest request) {
        AdminServiceExtension.checkAdmin(user);

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        account.setIsActive(request.getIsActive());
        _accountRepository.save(account);

        if (!Boolean.TRUE.equals(request.getIsActive())) {
            _authService.revokeTokens(accountId);
        }

        return true;
    }

    public AccountResponse update(UserHeader user, UUID accountId, AccountUpdateRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        String name = request.getName().trim();
        String phone = request.getPhone().trim();
        boolean isSelf = accountId.toString().equals(user.getId());
        boolean isAdminChanged = !request.getIsAdmin().equals(account.getIsAdmin());
        boolean isNameChanged = !name.equals(account.getName());
        boolean isPhoneChanged = !phone.equals(account.getPhone());

        if (isSelf && isAdminChanged) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }
        if (isSelf && request.getPassword() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    ErrorMessage.ACCOUNT_CANNOT_RESET_SELF_PASSWORD);
        }
        if (isPhoneChanged && _accountRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        account.setName(name);
        account.setPhone(phone);
        account.setIsAdmin(request.getIsAdmin());
        if (request.getPassword() != null) {
            account.setPwHashed(EncryptService.encode(request.getPassword()));
        }

        try {
            account = _accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        if (request.getPassword() != null) {
            _authService.revokeTokens(accountId);
        } else if (isAdminChanged || isNameChanged || isPhoneChanged) {
            _authService.revokeAccessTokens(accountId);
        }

        return _accountMapper.toResponse(account);
    }

    @Transactional
    public AccountResponse create(UserHeader user, AccountCreateRequest request) {
        AdminServiceExtension.checkAdmin(user);

        String phone = request.getPhone().trim();

        if (_accountRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        Account account = Account.builder()
                .name(request.getName().trim())
                .phone(phone)
                .pwHashed(EncryptService.encode(request.getPassword()))
                .isAdmin(Boolean.TRUE.equals(request.getIsAdmin()))
                .isActive(request.getIsActive() == null || request.getIsActive())
                .build();

        try {
            account = _accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        return _accountMapper.toResponse(account);
    }

    public boolean delete(UserHeader user, UUID accountId) {
        AdminServiceExtension.checkAdmin(user);

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_DELETE_SELF);
        }

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        try {
            _accountRepository.delete(account);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_IN_USE);
        }

        _authService.revokeTokens(accountId);

        return true;
    }

    public PagedResponse<AccountResponse> search(UserHeader user, TableFilterRequest request) {
        AdminServiceExtension.checkAdmin(user);

        Specification<Account> specification = SpecificationBuilder.build(request, AccountFilterConfig.CONFIG);
        Pageable pageable = SpecificationBuilder.toPageable(request, AccountFilterConfig.CONFIG);
        Page<Account> page = _accountRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _accountMapper::toResponses);
    }

    public static class AdminServiceExtension {
        private AdminServiceExtension() {
        }

        public static void checkAdmin(UserHeader user) {
            if (!Boolean.TRUE.equals(user.getIsAdmin())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
            }
        }
    }
}
