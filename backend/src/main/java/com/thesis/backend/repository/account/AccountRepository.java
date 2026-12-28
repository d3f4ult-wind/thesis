package com.thesis.backend.repository.account;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.thesis.backend.entity.account.Account;

/** Các câu truy vấn trên bảng tài khoản. */
public interface AccountRepository extends JpaRepository<Account, UUID>, JpaSpecificationExecutor<Account> {
    Optional<Account> findByPhone(String phone);

    boolean existsByPhone(String phone);

    /** Đã có quản trị viên nào đang hoạt động và mật khẩu còn dùng được chưa. */
    boolean existsByIsAdminTrueAndIsActiveTrueAndPwHashedNot(String pwHashed);
}
