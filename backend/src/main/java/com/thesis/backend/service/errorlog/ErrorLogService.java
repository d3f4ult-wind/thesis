package com.thesis.backend.service.errorlog;

import com.thesis.backend.dto.errorlog.response.ErrorLogDetail;
import com.thesis.backend.dto.errorlog.response.ErrorLogList;
import com.thesis.backend.dto.errorlog.response.ErrorLogSummary;
import com.thesis.backend.entity.errorlog.ErrorLog;
import com.thesis.backend.repository.errorlog.ErrorLogRepository;
import com.thesis.backend.shared.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * NHẬT KÝ LỖI HỆ THỐNG (D22): ghi lại mọi lỗi bất ngờ để Quản trị viên xem trên trang Quản trị → "Nhật ký lỗi".
 *
 * Luồng: một API gặp lỗi không lường trước (ví dụ NullPointerException)
 *   -> GlobalExceptionHandler.handleUnexpected(...) gọi record(...)
 *   -> lưu 1 dòng vào error_log với mã ngắn, ví dụ "E-7K3M9Q"
 *   -> người dùng thấy: "Đã xảy ra lỗi hệ thống (mã E-7K3M9Q). Lỗi đã được ghi lại cho quản trị viên."
 *   -> Quản trị viên mở Nhật ký lỗi, tìm mã đó, xem vết lỗi, sửa, rồi bấm "Đã xử lý".
 *
 * Tại sao không gửi email/Telegram ngay: chưa có máy chủ mail; ghi vào CSDL là đủ cho quy mô cửa hàng.
 * Sau này muốn báo ngay cho quản trị viên thì thêm đoạn gửi tin nhắn vào hàm record().
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ErrorLogService {

    /** Bộ ký tự cho mã lỗi: bỏ 0/O, 1/I/L cho khỏi đọc nhầm khi người dùng đọc mã qua điện thoại. */
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int MAX_STACK = 20_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ErrorLogRepository _repository;




    /**
     * Ghi một lỗi bất ngờ và trả về MÃ LỖI để báo cho người dùng.
     *
     * Ví dụ: record(new NullPointerException(...), request) -> "E-7K3M9Q"
     *
     * Lý do REQUIRES_NEW: ghi nhật ký trong một transaction RIÊNG, không dính vào transaction của nghiệp vụ
     * vừa lỗi (transaction đó đã/ sẽ bị huỷ – rollback).
     * Không bao giờ ném lỗi ra ngoài: nếu ghi CSDL cũng hỏng (ví dụ mất kết nối) thì chỉ ghi ra file log,
     * vẫn trả về mã để người dùng có thông báo.
     *
     * @param ex      lỗi đã xảy ra
     * @param request yêu cầu HTTP đang xử lý (lấy method + đường dẫn); có thể null
     * @return mã lỗi dạng "E-XXXXXX"
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String record(Throwable ex, HttpServletRequest request) {
        // Bước 1: Sinh mã ngắn ngẫu nhiên.
        String code = newCode();
        // Bước 2: Luôn ghi ra file log của ứng dụng (kể cả khi bước 3 hỏng) – kèm đủ vết lỗi.
        log.error("Lỗi hệ thống {} tại {} {}", code,
                request == null ? "-" : request.getMethod(), request == null ? "-" : request.getRequestURI(), ex);
        // Bước 3: Lưu vào bảng error_log.
        try {
            ErrorLog e = new ErrorLog();
            e.setErrorCode(code);
            e.setOccurredAt(LocalDateTime.now());
            e.setUsername(currentUsername());
            if (request != null) {
                e.setHttpMethod(request.getMethod());
                e.setPath(cut(request.getRequestURI(), 255));
            }
            e.setExceptionType(cut(ex.getClass().getName(), 255));
            e.setMessage(cut(ex.getMessage(), 1000));
            e.setStackTrace(cut(stackTraceOf(ex), MAX_STACK));
            _repository.save(e);
        } catch (RuntimeException saveError) {
            log.error("Không ghi được nhật ký lỗi {} vào CSDL", code, saveError);
        }
        return code;
    }

    /**
     * Danh sách lỗi mới nhất (tối đa 200).
     *
     * @param unresolvedOnly true = chỉ lỗi chưa xử lý
     */
    @Transactional(readOnly = true)
    public ErrorLogList list(boolean unresolvedOnly) {
        List<ErrorLog> rows = unresolvedOnly
                ? _repository.findTop200ByResolvedFalseOrderByIdDesc()
                : _repository.findTop200ByOrderByIdDesc();
        return new ErrorLogList(_repository.countByResolvedFalse(),
                rows.stream().map(ErrorLogSummary::from).toList());
    }

    /**
     * Chi tiết một lỗi kèm vết lỗi.
     *
     * @throws ApiException NOT_FOUND (404) – id không tồn tại
     */
    @Transactional(readOnly = true)
    public ErrorLogDetail get(Long id) {
        ErrorLog e = find(id);
        return new ErrorLogDetail(ErrorLogSummary.from(e), e.getStackTrace());
    }

    /**
     * Đánh dấu đã xử lý / chưa xử lý.
     *
     * @param resolved true = đã xử lý xong
     * @throws ApiException NOT_FOUND (404) – id không tồn tại
     */
    @Transactional
    public ErrorLogSummary markResolved(Long id, boolean resolved) {
        ErrorLog e = find(id);
        e.setResolved(resolved);
        e.setResolvedAt(resolved ? LocalDateTime.now() : null);
        e.setResolvedBy(resolved ? currentUsername() : null);
        return ErrorLogSummary.from(e);
    }

    // ------------------------------------------------------------------ tiện ích

    private ErrorLog find(Long id) {
        return _repository.findById(id).orElseThrow(() -> ApiException.notFound("Nhật ký lỗi", id));
    }

    /** Mã "E-" + 6 ký tự; thử lại nếu (rất hiếm) trùng mã đã có. */
    private String newCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder("E-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            try {
                if (!_repository.existsByErrorCode(code)) {
                    return code;
                }
            } catch (RuntimeException dbDown) {
                return code;   // CSDL hỏng: không kiểm tra được trùng, dùng luôn mã này
            }
        }
        return "E-" + System.currentTimeMillis();
    }

    /** Tên đăng nhập của người đang dùng; null nếu chưa đăng nhập. */
    private static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return cut(auth.getName(), 50);
    }

    /** Toàn bộ vết lỗi dạng chữ (như in ra màn hình console). */
    private static String stackTraceOf(Throwable ex) {
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    /** Cắt chuỗi cho vừa cột CSDL. */
    private static String cut(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
