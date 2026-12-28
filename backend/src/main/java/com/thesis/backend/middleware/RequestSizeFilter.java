package com.thesis.backend.middleware;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * CHẶN YÊU CẦU GỬI LÊN QUÁ LỚN, trước khi máy chủ đọc nội dung vào bộ nhớ.
 *
 * Lý do: trang đăng nhập ai cũng gọi được. Gửi một "mật khẩu" dài 90 MB vài lần cùng lúc là máy chủ hết bộ nhớ,
 * cả quán không bán được hàng. Gói dữ liệu lớn nhất cần dùng là 1.000 dòng Excel để xem lại, dưới 2 MB.
 * Gửi file Excel và ảnh không tính ở đây, vì đã có giới hạn riêng trong application.properties.
 *
 * Cú pháp: @Component để Spring tự gắn bộ lọc này cho mọi địa chỉ, HIGHEST_PRECEDENCE là chạy đầu tiên.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestSizeFilter extends OncePerRequestFilter {
    /** 2 MB = 2 x 1024 x 1024 byte. */
    private static final long MAX_SIZE = 2L * 1024 * 1024;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String contentType = request.getContentType();
        boolean isUpload = contentType != null
                && contentType.toLowerCase().startsWith(MediaType.MULTIPART_FORM_DATA_VALUE);
        // Trình duyệt luôn báo trước kích thước ở header Content-Length, đọc được số này mà chưa phải đọc nội dung
        long size = request.getContentLengthLong();
        // "Transfer-Encoding" = gửi từng khúc mà không nói tổng bao nhiêu. Giao diện không gửi kiểu này nên từ chối luôn
        boolean isUnknownSize = size < 0 && request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null;

        if (!isUpload && (size > MAX_SIZE || isUnknownSize)) {
            response.setStatus(HttpStatus.CONTENT_TOO_LARGE.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"status\":413,\"detail\":\"" + ErrorMessage.REQUEST_TOO_LARGE + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
