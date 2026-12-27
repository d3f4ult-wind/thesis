package com.thesis.backend.shared.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * LẤY ĐỊA CHỈ IP CỦA MÁY ĐANG GỌI (25/12/2026) – dùng cho nhật ký và để đếm số lần đăng nhập sai.
 *
 * Tại sao không tự đọc header "X-Forwarded-For" như trước? Header đó do người gửi viết, ai cũng tự bịa được:
 * mỗi lần gửi một IP khác nhau thì bộ đếm không bao giờ đủ số lần để khoá.
 * getRemoteAddr() là địa chỉ của kết nối mạng thật, không bịa được.
 *
 * Khi chạy thật, đứng trước ứng dụng là Caddy / Cloudflare, kết nối nào cũng tới từ chính máy đó. Vì vậy cấu hình triển khai
 * bật server.forward-headers-strategy=native: Tomcat chỉ tin X-Forwarded-For do máy đứng trước (mạng nội bộ) gửi,
 * rồi đặt lại getRemoteAddr() thành IP thật của khách. Code ở đây không phải làm gì thêm.
 */
public final class ClientIp {

    // Constructor private: lớp chỉ có hàm static, không cho tạo đối tượng.
    private ClientIp() {
    }

    /** IP của yêu cầu truyền vào; null -> "unknown". */
    public static String of(HttpServletRequest request) {
        return request == null || request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    /** IP của yêu cầu ĐANG xử lý; chạy ngoài một yêu cầu HTTP (unit test, lúc khởi động) -> null. */
    public static String current() {
        // RequestContextHolder: nơi Spring giữ yêu cầu của luồng hiện tại, khỏi phải truyền request qua từng hàm.
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a ? of(a.getRequest()) : null;
    }
}
