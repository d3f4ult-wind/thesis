package com.thesis.backend.service.account;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.mapper.account.AccountMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.shared.constant.ErrorMessage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository _accountRepository;
    private final AccountMapper _accountMapper;

    public AccountResponse get(UUID id) {
        Account account = _accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.ACCOUNT_NOT_FOUND));
        return _accountMapper.toResponse(account);
    }

    public List<AccountResponse> getAll() {
        List<Account> accounts = _accountRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        return _accountMapper.toResponses(accounts);
    }
}
