package com.thesis.backend.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CHO TRÌNH DUYỆT GIỮ LẠI CÁC FILE THƯ VIỆN GIAO DIỆN (25/12/2026).
 *
 * Mặc định Spring Security gắn "Cache-Control: no-store" vào mọi phản hồi, tức là mỗi lần mở trang phải tải lại hết.
 * Với trang của mình thì tốt (sửa xong là thấy ngay), nhưng với thư viện Bootstrap, phông chữ… khoảng 700 KB thì phí,
 * điện thoại dùng 4G sẽ chậm. Các file này nằm trong thư mục có ghi số phiên bản, không bao giờ thay nội dung,
 * nên cho trình duyệt giữ 1 năm.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Thư mục giao diện, ví dụ "file:../frontend/" (application.properties). */
    @Value("${spring.web.resources.static-locations}")
    private String _frontendLocation;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/vendor/**")
                .addResourceLocations(_frontendLocation + "assets/vendor/")
                // immutable = "file này không bao giờ đổi", trình duyệt khỏi hỏi lại máy chủ kể cả khi bấm tải lại trang.
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
