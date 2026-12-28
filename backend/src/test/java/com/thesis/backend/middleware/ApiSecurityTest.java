package com.thesis.backend.middleware;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.thesis.backend.support.DatabaseTest;

/**
 * Cổng vào của API: chưa đăng nhập thì không vào được đâu, trang lạ không gọi được, gửi quá lớn thì bị chặn.
 *
 * Cú pháp: MockMvc giả làm trình duyệt gửi yêu cầu tới máy chủ, đi qua đủ các bộ lọc như thật.
 */
@AutoConfigureMockMvc
class ApiSecurityTest extends DatabaseTest {
    @Autowired
    private MockMvc _mockMvc;

    @ParameterizedTest
    @ValueSource(strings = { "/product/category", "/supplier", "/statistic/time", "/auth/switchable",
            "/admin/shop/1/account", "/excel/template", "/v3/api-docs", "/swagger-ui/index.html", "/khong-co-that" })
    @DisplayName("Chưa đăng nhập thì mọi địa chỉ đều trả 401, kể cả trang liệt kê API")
    void requiresLogin(String path) throws Exception {
        _mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Vé bịa ra thì coi như chưa đăng nhập")
    void rejectsForgedToken() throws Exception {
        _mockMvc.perform(get("/supplier").header(HttpHeaders.AUTHORIZATION,
                "Bearer eyJhbGciOiJub25lIn0.eyJpZCI6IjEiLCJpc0FkbWluIjp0cnVlLCJpc0FjdGl2ZSI6dHJ1ZX0."))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Trang web lạ gọi vào thì trình duyệt chặn, giao diện của mình thì được")
    void allowsOnlyOurFrontend() throws Exception {
        _mockMvc.perform(options("/auth/refresh").header(HttpHeaders.ORIGIN, "https://trang-la.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        _mockMvc.perform(options("/auth/refresh").header(HttpHeaders.ORIGIN, "http://localhost:3001")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3001"));
    }

    @Test
    @DisplayName("Gửi mật khẩu dài 3 MB vào trang đăng nhập thì bị chặn, không đọc vào bộ nhớ")
    void rejectsHugeRequests() throws Exception {
        _mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"0900000000\",\"password\":\"" + "a".repeat(3 * 1024 * 1024) + "\"}"))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.detail").value("Dữ liệu gửi lên quá lớn."));
    }

    @Test
    @DisplayName("Thiếu ô bắt buộc thì báo câu tiếng Việt, không lộ chi tiết kỹ thuật")
    void explainsInvalidInput() throws Exception {
        _mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"phone\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
