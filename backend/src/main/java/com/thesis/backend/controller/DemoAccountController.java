package com.thesis.backend.controller;

import com.thesis.backend.dto.auth.response.DemoAccount;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * DANH SÁCH TÀI KHOẢN DÙNG THỬ cho trang đăng nhập (25/12/2026). Không cần đăng nhập vì trang đăng nhập gọi.
 *
 * Chỉ trả danh sách khi chạy ở profile "demo". Chạy thật thì luôn trả danh sách rỗng.
 * Trước đây SĐT và mật khẩu demo viết thẳng trong login.html, nên chạy thật khách mở trang cũng nhìn thấy.
 * Các tài khoản này nằm trong db/demo/V0902__demo_accounts.sql, CSDL thật không có.
 */
@RestController
@RequiredArgsConstructor
public class DemoAccountController {

    /** Environment: đối tượng của Spring cho biết app đang chạy với profile nào, có những cấu hình gì. */
    private final Environment _environment;

    /** GET /api/auth/demo-accounts */
    @GetMapping("/api/auth/demo-accounts")
    public List<DemoAccount> list() {
        if (!_environment.acceptsProfiles(Profiles.of("demo"))) {
            return List.of();   // danh sách rỗng
        }
        return List.of(
                new DemoAccount("Mẹ (Chủ)", "0900000002", "me123", "2222"),
                new DemoAccount("Bố (Chủ)", "0900000001", "bo123", "1111"),
                new DemoAccount("Con gái (Chủ)", "0900000003", "con123", "3333"),
                new DemoAccount("Nhân viên A", "0900000004", "nhanvien123", "4444"),
                new DemoAccount("Quản trị viên", "0900000000", "admin123", null));
    }
}
