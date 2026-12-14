package com.thesis.backend.service.account;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.request.AccountUpdateActiveRequest;
import com.thesis.backend.dto.account.request.AccountUpdateRoleRequest;
import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.mapper.account.AccountMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final AccountRepository _accountRepository;
    private final AccountMapper _accountMapper;

    @Transactional
    public boolean updateActive(UserHeader user, UUID accountId, AccountUpdateActiveRequest request) {
        if (!RoleService.hasRole(user.getRoleCode(), RoleService.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        account.setIsActive(request.getIsActive());
        _accountRepository.save(account);

        return true;
    }

    @Transactional
    public boolean updateRole(UserHeader user, UUID accountId, AccountUpdateRoleRequest request) {
        if (!RoleService.hasRole(user.getRoleCode(), RoleService.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }

        if (accountId.toString().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_CANNOT_UPDATE_SELF);
        }

        String roleCode = request.getRoleCode().trim();
        if (roleCode.length() > RoleService.ROLE_COUNT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.ACCOUNT_ROLE_INVALID);
        }

        Account account = _accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));

        account.setRoleCode(roleCode);
        _accountRepository.save(account);

        return true;
    }

    public List<AccountResponse> getAll(UserHeader user) {
        if (!RoleService.hasRole(user.getRoleCode(), RoleService.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.ACCOUNT_FORBIDDEN);
        }
        
        List<Account> accounts = _accountRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        return _accountMapper.toResponses(accounts);
    }
}
