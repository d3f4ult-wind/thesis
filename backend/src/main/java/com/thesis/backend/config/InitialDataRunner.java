package com.thesis.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.shared.encrypt.Encrypt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * TẠO TÀI KHOẢN ADMIN ĐẦU TIÊN khi CSDL chưa có tài khoản nào (lần chạy đầu trên máy mới).
 * Chuyển từ config/InitialDataRunner của bản gốc; đổi "username" thành SĐT (REFACTOR.md R08).
 *
 * Lấy SĐT + mật khẩu từ cấu hình app.initial-account.* (biến môi trường APP_ADMIN_PHONE, APP_ADMIN_PASSWORD
 * trong file .env) – không ghi cứng trong code để khỏi lộ mật khẩu lên git.
 * Sau khi đăng nhập ADMIN, hãy tạo tài khoản cho chủ cửa hàng / nhân viên ở màn hình Quản trị.
 * Profile demo đã có sẵn 5 tài khoản (db/demo/V0902) nên lớp này không làm gì.
 */
// @Component: Spring tự tạo đối tượng. "implements ApplicationRunner": Spring gọi run(...) MỘT LẦN ngay sau khi khởi động xong.
// @Slf4j (Lombok): tạo sẵn biến "log" để ghi nhật ký (log.info, log.warn…).
@Slf4j
@Component
@RequiredArgsConstructor
public class InitialDataRunner implements ApplicationRunner {
    private final AccountRepository _accountRepository;
    private final AppProperties _props;

    /**
     * Chạy lúc khởi động: có tài khoản rồi thì thôi; chưa có thì tạo ADMIN từ cấu hình.
     *
     * @throws IllegalStateException nếu chưa có tài khoản nào mà cũng chưa đặt APP_ADMIN_PASSWORD
     *                               (dừng khởi động để người cài đặt biết phải làm gì)
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Bước 1: đã có tài khoản -> không làm gì (đây là trường hợp thường gặp).
        if (_accountRepository.count() > 0) {
            return;
        }

        // Bước 2: đọc cấu hình; thiếu mật khẩu / SĐT -> báo lỗi rõ ràng.
        AppProperties.InitialAccount cfg = _props.initialAccount();
        if (cfg == null || !StringUtils.hasText(cfg.phone()) || !StringUtils.hasText(cfg.password())) {
            throw new IllegalStateException(
                    "Chưa có tài khoản nào. Hãy đặt biến môi trường APP_ADMIN_PHONE và APP_ADMIN_PASSWORD (file .env) rồi chạy lại.");
        }

        // Bước 3: tạo ADMIN (không PIN, không người bán – quy tắc D15).
        Account admin = Account.builder()
                .phone(cfg.phone())
                .displayName("Quản trị viên")
                .roleCode(Role.ADMIN.code())
                .pwHashed(Encrypt.encode(cfg.password()))
                .isActive(true)
                .build();
        _accountRepository.save(admin);
        log.info("Đã tạo tài khoản ADMIN '{}'. Hãy đăng nhập và tạo tài khoản cho chủ cửa hàng.", cfg.phone());
    }
}
