package com.thesis.backend.mapper.account;

import java.util.List;

import org.mapstruct.Mapper;

import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountResponse toResponse(Account account);

    List<AccountResponse> toResponses(List<Account> accounts);
}
