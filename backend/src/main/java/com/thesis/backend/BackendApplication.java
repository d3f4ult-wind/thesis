package com.thesis.backend;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ĐIỂM KHỞI ĐỘNG của backend (bộ khung). Chạy hàm main -> Spring Boot dựng toàn bộ ứng dụng.
 *
 * Hai dòng thêm khi refactor (giữ nguyên cách làm của QlbhApplication bản gốc):
 *   - @ConfigurationPropertiesScan: tự tìm các class @ConfigurationProperties (config/AppProperties)
 *     để đọc các khoá app.* trong application.properties.
 *   - TimeZone.setDefault(Asia/Ho_Chi_Minh): mọi LocalDateTime.now() đều là GIỜ VIỆT NAM, kể cả khi
 *     máy chủ đặt múi giờ khác (máy cloud thường là UTC). Ngày giờ nghiệp vụ (ngày bán, ngày nhập…)
 *     lưu dạng giờ địa phương – xem REFACTOR.md R06.
 */
// @SpringBootApplication = gộp 3 annotation: đánh dấu class cấu hình + bật tự cấu hình của Spring Boot
// + quét mọi class có @Component/@Service/@RestController… trong package com.thesis.backend và các package con.
@SpringBootApplication
@ConfigurationPropertiesScan
public class BackendApplication {

	public static void main(String[] args) {
		// Đặt múi giờ mặc định TRƯỚC khi Spring khởi động (trước khi có bất kỳ LocalDateTime.now() nào).
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
		SpringApplication.run(BackendApplication.class, args);
	}

}
