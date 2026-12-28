package com.thesis.backend.service.account;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.mapper.account.AccountMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.account.AdminService.AdminServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;

/** Xem thông tin tài khoản: ai cũng xem được của mình, xem của người khác thì phải là quản trị viên. */
@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository _accountRepository;
    private final AccountMapper _accountMapper;

    public AccountResponse get(UserHeader user, UUID id) {
        if (!id.toString().equals(user.getId())) {
            AdminServiceExtension.checkAdmin(user);
        }

        Account account = _accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));
        return _accountMapper.toResponse(account);
    }
}
