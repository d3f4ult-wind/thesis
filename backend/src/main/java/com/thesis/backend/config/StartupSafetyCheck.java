package com.thesis.backend.config;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * KIỂM TRA CẤU HÌNH LÚC KHỞI ĐỘNG (25/12/2026).
 *
 * Nhiều lỗ hổng không nằm ở code mà ở chỗ quên đổi cấu hình khi đem đi chạy thật: để nguyên khoá JWT mẫu (ai đọc file mẫu trên mạng
 * cũng tự tạo được token của chủ), chạy nhầm chế độ demo (mật khẩu công khai), hoặc nối MySQL bằng root.
 *
 * Chạy thật (APP_ENV=production): thấy một trong các lỗi này thì DỪNG, không cho khởi động, in ra cần sửa gì.
 * Lúc lập trình: chỉ in cảnh báo, vẫn chạy.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupSafetyCheck {

    private final Environment _environment;

    /**
     * Chạy kiểm tra.
     * @PostConstruct: Spring gọi hàm này ngay sau khi tạo xong đối tượng, tức là TRƯỚC khi mở cổng web. Không dùng ApplicationRunner
     * như InitialDataRunner, vì ApplicationRunner chạy sau khi cổng đã mở, lúc đó khách đã gửi yêu cầu vào được rồi.
     *
     * @throws IllegalStateException khi chạy thật mà cấu hình không an toàn
     */
    @PostConstruct
    void check() {
        List<String> problems = findProblems();
        if (problems.isEmpty()) {
            return;
        }
        String text = "Cấu hình chưa an toàn:\n  - " + String.join("\n  - ", problems);
        if ("production".equalsIgnoreCase(_environment.getProperty("app.env"))) {
            throw new IllegalStateException(text + "\nSửa trong file .env rồi chạy lại.");
        }
        log.warn("{}\n(Đang ở chế độ lập trình nên vẫn chạy. Khi chạy thật – APP_ENV=production – ứng dụng sẽ từ chối khởi động.)", text);
    }

    /** Danh sách các vấn đề tìm thấy, mỗi vấn đề một câu; rỗng = ổn. (Không private để unit test gọi được.) */
    List<String> findProblems() {
        List<String> problems = new ArrayList<>();
        // getProperty(tên, giá trị mặc định): đọc cấu hình, không có thì lấy chuỗi rỗng để khỏi phải kiểm tra null.
        String secret = _environment.getProperty("jwt.secret", "");
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            problems.add("JWT_SECRET ngắn hơn 32 ký tự: không ký được token nên không ai đăng nhập được.");
        } else if (secret.toLowerCase(Locale.ROOT).replace('_', '-').startsWith("doi-chuoi")) {
            // Hai file mẫu ghi "doi-chuoi-nay-thanh..." và "DOI_CHUOI_NGAU_NHIEN..." -> đổi về cùng một kiểu rồi so.
            problems.add("JWT_SECRET vẫn là chuỗi mẫu. Ai đọc file mẫu cũng tự tạo được token đăng nhập. Tạo chuỗi ngẫu nhiên mới.");
        }
        if ("root".equalsIgnoreCase(_environment.getProperty("spring.datasource.username", ""))) {
            problems.add("Đang nối MySQL bằng tài khoản root. Tạo tài khoản riêng cho app (deploy/windows/tao-user-mysql.sql).");
        }
        // Mật khẩu mẫu trong tao-user-mysql.sql, qlbh-service.xml, chay-thu.bat: DOI_MAT_KHAU_QLBH_APP.
        if (_environment.getProperty("spring.datasource.password", "").toUpperCase(Locale.ROOT).startsWith("DOI_MAT_KHAU")) {
            problems.add("MYSQL_PASSWORD vẫn là chữ mẫu trong file hướng dẫn. Đặt mật khẩu khác cho tài khoản MySQL của app.");
        }
        if (_environment.acceptsProfiles(Profiles.of("demo"))) {
            problems.add("Đang chạy chế độ demo, có sẵn các tài khoản với mật khẩu ai cũng biết.");
        }
        return problems;
    }
}
