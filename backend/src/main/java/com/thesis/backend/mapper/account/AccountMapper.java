package com.thesis.backend.mapper.account;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.account.response.AccountResponse;
import com.thesis.backend.entity.account.Account;

/** Đổi tài khoản trong database thành dạng trả về, bỏ mật khẩu và PIN lại phía sau. MapStruct tự viết phần thân. */
@Mapper(componentModel = "spring")
public interface AccountMapper {
    @Mapping(target = "hasPin", expression = "java(account.getPinHashed() != null)")
    AccountResponse toResponse(Account account);

    List<AccountResponse> toResponses(List<Account> accounts);
}
