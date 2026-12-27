package com.thesis.backend.shared.controller;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.util.ClientIp;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * LỚP CHA CỦA MỌI CONTROLLER (bộ khung): lấy người đang đăng nhập + dựng phản hồi lỗi ProblemDetail (RFC 7807).
 *
 * Sửa khi refactor (REFACTOR.md R13, R16) – các chỗ sửa đều ghi chú "(refactor)":
 *   1. getUserHeader(): lấy người đăng nhập do middleware/JwtAuthFilter đặt vào SecurityContext (dữ liệu đọc lại từ CSDL,
 *      luôn mới nhất). (25/12/2026: bỏ phần tự giải mã JWT của bộ khung, vì token giờ không còn chứa SĐT, vai trò.)
 *   2. handleException(): với ApiException thì thêm "code" (mã lỗi cố định cho frontend, ví dụ INSUFFICIENT_STOCK)
 *      và "details" (chi tiết, ví dụ danh sách hàng thiếu) vào JSON – frontend của dự án gốc dựa vào hai trường này.
 *      Lỗi nào không có code riêng thì code = tên mã HTTP (ví dụ "NOT_FOUND").
 * Ví dụ JSON lỗi: {"type":"about:blank","title":"Conflict","status":409,"detail":"Không đủ hàng trong kho",
 *                  "instance":"/api/orders","code":"INSUFFICIENT_STOCK","details":[...],"traceId":"a1b2c3d4"}
 */
@Slf4j
public abstract class BaseController {
    @Value("${app.env}")
    private String _env;

    protected HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    protected UserHeader getUserHeader() {
        // (refactor) Người đăng nhập đã được JwtAuthFilter đặt sẵn -> dùng luôn.
        // "instanceof UserHeader me": kiểm tra kiểu và gán vào biến me trong một bước (Java 16+).
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserHeader me) {
            return me;
        }
        // Chưa đăng nhập (hoặc đang gọi /api/auth/login) -> người dùng rỗng, id = "".
        return new UserHeader();
    }

    protected ResponseEntity<ProblemDetail> handleException(Exception ex) {
        HttpServletRequest request = getCurrentRequest();
        UserHeader user = getUserHeader();

        String userId = user.getId().isBlank() ? "anonymous" : user.getId();
        String phone = user.getPhone();
        String method = request != null ? request.getMethod() : "UNKNOWN";
        String path = request != null ? request.getRequestURI() : "UNKNOWN";
        String ipAddress = ClientIp.of(request);
        // Mã để tìm lại dòng log của đúng yêu cầu này. Người gửi được tự đặt mã qua header X-Trace-Id, nhưng chỉ nhận chữ, số và
        // dấu gạch nối, tối đa 36 ký tự – không cho chèn chữ lạ vào file log (25/12/2026).
        String sent = request == null ? null : request.getHeader("X-Trace-Id");
        String traceId = sent != null && sent.matches("[A-Za-z0-9-]{1,36}")
                ? sent
                : UUID.randomUUID().toString().substring(0, 8);

        HttpStatusCode status = HttpStatus.INTERNAL_SERVER_ERROR;
        String detail = ex.getMessage();
        // (refactor) mã lỗi cố định + chi tiết kèm theo – chỉ ApiException có.
        String code = null;
        Object details = null;

        // (refactor) ApiException là con của ResponseStatusException nên phải xét TRƯỚC.
        if (ex instanceof ApiException ae) {
            status = ae.getStatusCode();
            detail = ae.getReason();      // câu tiếng Việt (getMessage() có thêm tiền tố "409 CONFLICT ...")
            code = ae.getCode();
            details = ae.getDetails();
        } else if (ex instanceof ResponseStatusException rse) {
            status = rse.getStatusCode();
            detail = rse.getReason() != null ? rse.getReason() : rse.getMessage();
        } else if (ex instanceof MethodArgumentNotValidException manve) {
            status = HttpStatus.BAD_REQUEST;
            detail = manve.getBindingResult().getFieldErrors().stream()
                    .map(err -> err.getField() + ": " + err.getDefaultMessage())
                    .findFirst()
                    .orElse("Dữ liệu không hợp lệ");
        } else if (ex instanceof ErrorResponse er) {
            status = er.getStatusCode();
            detail = er.getBody().getDetail() != null ? er.getBody().getDetail() : ex.getMessage();
        }

        // (refactor) ApiException là lỗi nghiệp vụ CỐ Ý ném ra (kể cả mã 5xx như 501 "chưa hỗ trợ") -> trả đúng như 4xx.
        if (!status.is5xxServerError() || ex instanceof ApiException) {
            log.warn(
                    "Request failed [{}] | UserId: {} | Phone: {} | TraceId: {} | Method: {} | Path: {} | IpAddress: {} | Message: {}",
                    status.value(), userId, phone, traceId, method, path, ipAddress, detail, ex);
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
            // (refactor) setProperty: thêm trường tuỳ ý vào JSON (nằm cùng cấp với status, detail).
            problem.setProperty("code", code != null ? code : defaultCode(status));
            if (details != null) {
                problem.setProperty("details", details);
            }
            problem.setProperty("traceId", traceId);
            return ResponseEntity.status(status).body(problem);
        }

        log.error(
                "Request error [500] | UserId: {} | Phone: {} | TraceId: {} | Method: {} | Path: {} | IpAddress: {}",
                userId, phone, traceId, method, path, ipAddress, ex);

        String responseDetail = "production".equalsIgnoreCase(_env)
                ? "Có lỗi xảy ra trong quá trình xử lý"
                : ex.getMessage();

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, responseDetail);
        problem.setProperty("code", "INTERNAL_ERROR");   // (refactor) GlobalExceptionHandler thêm mã E-XXXXXX sau
        problem.setProperty("traceId", traceId);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    /** (refactor) Mã lỗi mặc định = tên mã HTTP, ví dụ 404 -> "NOT_FOUND", 401 -> "UNAUTHORIZED". */
    private static String defaultCode(HttpStatusCode status) {
        // HttpStatus.resolve: đổi số sang hằng HttpStatus; mã lạ thì null.
        HttpStatus known = HttpStatus.resolve(status.value());
        return known != null ? known.name() : "ERROR";
    }
}
