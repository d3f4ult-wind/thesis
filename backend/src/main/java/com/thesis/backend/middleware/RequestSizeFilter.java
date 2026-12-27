package com.thesis.backend.middleware;

import com.thesis.backend.shared.exception.ApiException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * CHẶN YÊU CẦU CÓ DỮ LIỆU GỬI KÈM QUÁ LỚN (25/12/2026).
 *
 * Chống chuyện gì? Trang đăng nhập ai cũng gọi được. Gửi một "mật khẩu" dài 90 MB thì máy chủ phải đọc hết vào bộ nhớ rồi mới biết
 * là sai. Đã thử thật: 6 yêu cầu như vậy cùng lúc là app hết bộ nhớ (OutOfMemoryError), cả nhà không bán được hàng.
 *
 * Dữ liệu lớn nhất mà app cần là một đơn 200 món, khoảng 20 KB. Giới hạn 1 MB là quá dư.
 * Gửi ảnh sản phẩm (multipart) không tính ở đây, vì đã có giới hạn riêng trong application.properties (3 MB).
 */
// @Component: Spring tự gắn bộ lọc này cho mọi đường dẫn. @Order(HIGHEST_PRECEDENCE): chạy đầu tiên, trước cả bước xác thực.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestSizeFilter extends OncePerRequestFilter {

    /** 1 MB = 1024 × 1024 byte. */
    private static final long MAX_BYTES = 1024 * 1024;

    private final HandlerExceptionResolver _resolver;

    /** Viết constructor tay (không dùng Lombok) vì cần @Qualifier để chọn đúng bean, giống config/SecurityConfig. */
    public RequestSizeFilter(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        _resolver = resolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String type = request.getContentType();
        boolean isUpload = type != null && type.toLowerCase().startsWith("multipart/");
        // Kích thước ghi trong header Content-Length, xem được TRƯỚC khi đọc dữ liệu; không khai báo thì là -1.
        long length = request.getContentLengthLong();
        // "Transfer-Encoding: chunked" = gửi từng khúc, không nói trước tổng bao nhiêu. Trình duyệt không gửi kiểu này cho app,
        // chỉ có kẻ muốn né giới hạn mới dùng -> từ chối luôn.
        boolean unknownSize = length < 0 && request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null;

        if (!isUpload && (length > MAX_BYTES || unknownSize)) {
            // Không gọi chain.doFilter -> dừng ở đây. GlobalExceptionHandler đổi lỗi thành JSON 413.
            _resolver.resolveException(request, response, null,
                    new ApiException(HttpStatus.CONTENT_TOO_LARGE, "REQUEST_TOO_LARGE", "Dữ liệu gửi lên quá lớn."));
            return;
        }
        chain.doFilter(request, response);
    }
}
