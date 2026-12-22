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
import com.thesis.backend.dto.account.request.AccountUpdateRoleRequest;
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
        checkAdminRole(user);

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

    public boolean updateRole(UserHeader user, UUID accountId, AccountUpdateRoleRequest request) {
        checkAdminRole(user);

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }

        String roleCode = validateRoleCode(request.getRoleCode());

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        account.setRoleCode(roleCode);
        _accountRepository.save(account);
        _authService.revokeAccessTokens(accountId);

        return true;
    }

    @Transactional
    public AccountResponse create(UserHeader user, AccountCreateRequest request) {
        checkAdminRole(user);

        String phone = request.getPhone().trim();
        String roleCode = validateRoleCode(request.getRoleCode());

        if (_accountRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.ACCOUNT_PHONE_EXISTS);
        }

        Account account = Account.builder()
                .phone(phone)
                .pwHashed(EncryptService.encode(request.getPassword()))
                .roleCode(roleCode)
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
        checkAdminRole(user);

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
        checkAdminRole(user);

        Specification<Account> specification = SpecificationBuilder.build(request, AccountFilterConfig.CONFIG);
        Pageable pageable = SpecificationBuilder.toPageable(request, AccountFilterConfig.CONFIG);
        Page<Account> page = _accountRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _accountMapper::toResponses);
    }

    private String validateRoleCode(String roleCode) {
        String value = roleCode.trim();
        if (value.length() > RoleService.ROLE_COUNT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_ROLE_INVALID);
        }
        return value;
    }

    private void checkAdminRole(UserHeader user) {
        if (!RoleService.hasRole(user.getRoleCode(), RoleService.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }
    }
}
