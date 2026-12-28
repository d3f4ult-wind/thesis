package com.thesis.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.auth.EncryptService;
import com.thesis.backend.service.auth.SecretRules;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * TẠO QUẢN TRỊ VIÊN ĐẦU TIÊN lúc khởi động, lấy số điện thoại và mật khẩu từ file .env
 * (APP_ADMIN_PHONE, APP_ADMIN_PASSWORD).
 *
 * Bản cũ để sẵn tài khoản 0987654321 / 123456 trong file migration, ai đọc được code là đăng nhập được.
 *
 * Cú pháp: "implements ApplicationRunner" = Spring gọi hàm run đúng một lần, ngay sau khi khởi động xong.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {
    /** Mật khẩu của tài khoản mặc định đã bị vô hiệu ở V0010. Chuỗi này không khớp với mật khẩu nào. */
    private static final String DISABLED_PASSWORD = "!";

    private final AccountRepository _accountRepository;

    @Value("${app.env}")
    private String _env;

    @Value("${app.admin.phone:}")
    private String _phone;

    @Value("${app.admin.password:}")
    private String _password;

    /**
     * Đã có quản trị viên dùng được thì không làm gì.
     *
     * @throws IllegalStateException khi chưa có quản trị viên mà file .env cũng chưa điền, hoặc chạy thật mà mật khẩu yếu.
     *                               Dừng luôn từ lúc khởi động thì người cài đặt biết ngay phải sửa gì
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (_accountRepository.existsByIsAdminTrueAndIsActiveTrueAndPwHashedNot(DISABLED_PASSWORD)) {
            return;
        }
        if (_phone.isBlank() || _password.isBlank()) {
            throw new IllegalStateException("Chưa có quản trị viên. Hãy điền APP_ADMIN_PHONE và APP_ADMIN_PASSWORD "
                    + "vào file backend/.env." + _env + " rồi chạy lại.");
        }
        checkPassword();

        // Số điện thoại này đã có tài khoản quản trị (bản cũ, đang bị vô hiệu) thì đặt mật khẩu mới cho nó, chưa có thì tạo
        Account admin = _accountRepository.findByPhone(_phone.trim())
                .orElseGet(() -> Account.builder().phone(_phone.trim()).name("Quản trị viên").build());
        if (admin.getId() != null && !Boolean.TRUE.equals(admin.getIsAdmin())) {
            throw new IllegalStateException("APP_ADMIN_PHONE đang là số của một người bán. Hãy dùng số khác.");
        }
        admin.setIsAdmin(true);
        admin.setIsActive(true);
        admin.setPwHashed(EncryptService.encode(_password));
        _accountRepository.save(admin);
        log.info("Đã tạo quản trị viên {}. Hãy đăng nhập để tạo tài khoản cho người bán.", _phone.trim());
    }

    private void checkPassword() {
        try {
            SecretRules.checkPassword(_password, _phone.trim());
        } catch (ResponseStatusException e) {
            if ("production".equalsIgnoreCase(_env)) {
                throw new IllegalStateException("APP_ADMIN_PASSWORD chưa dùng được: " + e.getReason());
            }
            log.warn("APP_ADMIN_PASSWORD yếu: {} Đang ở chế độ lập trình nên vẫn tạo.", e.getReason());
        }
    }
}
