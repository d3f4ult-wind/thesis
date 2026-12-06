package com.thesis.backend.repository.account;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.account.Account;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByPhone(String phone);
}
