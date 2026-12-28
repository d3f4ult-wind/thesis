package com.thesis.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * NƠI CHƯƠNG TRÌNH BẮT ĐẦU CHẠY.
 *
 * Cú pháp: @SpringBootApplication = Spring tự tìm mọi class có @Service, @RestController, @Component trong gói này
 * và nối chúng lại với nhau. @EnableScheduling = cho phép chạy việc hẹn giờ (xem worker/ProductImageCleanupJob).
 * Phần "exclude" bỏ tài khoản tạm mà Spring Security tự tạo mỗi lần khởi động, vì dự án có bảng tài khoản riêng.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class BackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendApplication.class, args);
	}

}
