package com.thesis.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.minio.MinioClient;

/** Nối tới MinIO, kho chứa ảnh sản phẩm. Địa chỉ và mật khẩu lấy từ file .env. */
@Configuration
public class MinioConfig {
    @Value("${minio.url}")
    private String _url;

    @Value("${minio.access-key}")
    private String _accessKey;

    @Value("${minio.secret-key}")
    private String _secretKey;

    @Bean
    MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(_url)
                .credentials(_accessKey, _secretKey)
                .build();
    }
}
