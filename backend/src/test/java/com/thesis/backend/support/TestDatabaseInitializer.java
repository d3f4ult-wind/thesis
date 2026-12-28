package com.thesis.backend.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * TẠO DATABASE RIÊNG CHO TEST, tên là "<tên database thật>_test", ví dụ thesis_test.
 *
 * Lý do: test tạo cả trăm đơn hàng giả. Chạy thẳng vào database đang dùng thì doanh thu sai hết, mà sổ kho lại không
 * xoá được. Database test được xoá sạch và dựng lại từ đầu mỗi lần chạy.
 *
 * Cú pháp: ApplicationContextInitializer = đoạn code Spring gọi TRƯỚC khi tạo các đối tượng, nên kịp đổi địa chỉ database.
 */
public class TestDatabaseInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment env = context.getEnvironment();
        // POSTGRES_URL có dạng localhost:5432/thesis, cắt ở dấu / cuối cùng để lấy riêng địa chỉ và tên database
        String url = env.getRequiredProperty("POSTGRES_URL");
        int slash = url.lastIndexOf('/');
        String testDatabase = url.substring(slash + 1) + "_test";

        try (Connection connection = DriverManager.getConnection("jdbc:postgresql://" + url,
                env.getRequiredProperty("POSTGRES_USER"), env.getRequiredProperty("POSTGRES_PASSWORD"));
                Statement statement = connection.createStatement();
                ResultSet found = statement
                        .executeQuery("SELECT 1 FROM pg_database WHERE datname = '" + testDatabase + "'")) {
            if (!found.next()) {
                try (Statement create = connection.createStatement()) {
                    create.executeUpdate("CREATE DATABASE \"" + testDatabase + "\"");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không kết nối được PostgreSQL ở " + url
                    + ". Hãy bật bằng lệnh: docker compose --env-file .env.development up -d", e);
        }

        TestPropertyValues.of(
                "spring.datasource.url=jdbc:postgresql://" + url.substring(0, slash + 1) + testDatabase,
                "spring.flyway.clean-disabled=false",
                // Redis chia sẵn 16 ngăn đánh số 0 tới 15. App dùng ngăn 0, test dùng ngăn 15
                "spring.data.redis.database=15",
                "app.admin.phone=0900000000",
                "app.admin.password=quan tri vien test").applyTo(context);
    }
}
