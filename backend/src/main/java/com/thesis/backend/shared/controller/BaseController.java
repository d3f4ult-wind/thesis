package com.thesis.backend.shared.controller;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Lớp cha của mọi controller: lấy người đang đăng nhập, và đổi mọi loại lỗi thành câu trả lời JSON giống nhau.
 *
 * Mẫu câu trả lời lỗi (chuẩn ProblemDetail): { "status": 409, "detail": "câu tiếng Việt cho người dùng", ... }
 * Lỗi 4xx là lỗi do dữ liệu hoặc quyền, "detail" nói thẳng sai gì.
 * Lỗi 5xx là lỗi bất ngờ, "detail" chỉ có mã lỗi, chi tiết nằm ở nhật ký lỗi của quản trị viên.
 */
@Slf4j
public abstract class BaseController {
    /** Nhận ra lỗi ở một dòng hàng, ví dụ products[0].productQuantity, để báo "Dòng 1: ...". */
    private static final Pattern LINE_FIELD = Pattern.compile("^\\w+\\[(\\d+)]");

    protected HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    /** Người đang gọi API. Chưa đăng nhập thì trả về đối tượng rỗng chứ không trả null. */
    protected UserHeader getUserHeader() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getPrincipal() instanceof UserHeader user) ? user : new UserHeader();
    }

    protected ResponseEntity<ProblemDetail> handleException(Exception ex) {
        HttpServletRequest request = getCurrentRequest();
        UserHeader user = getUserHeader();
        String method = request != null ? request.getMethod() : "UNKNOWN";
        String path = request != null ? request.getRequestURI() : "UNKNOWN";

        ProblemDetail problem = toProblem(ex);
        if (problem.getStatus() < HttpStatus.INTERNAL_SERVER_ERROR.value()) {
            // Lỗi do người dùng gõ sai là chuyện thường, ghi một dòng ngắn, không in vết lỗi dài
            log.warn("Request failed [{}] | UserId: {} | Method: {} | Path: {} | IpAddress: {} | Message: {}",
                    problem.getStatus(), user.getId(), method, path, getClientIp(request), problem.getDetail());
            return ResponseEntity.status(problem.getStatus()).body(problem);
        }

        String code = recordError(ex, user, method, path);
        log.error("Request error [{}] {} | UserId: {} | Method: {} | Path: {} | IpAddress: {}",
                problem.getStatus(), code, user.getId(), method, path, getClientIp(request), ex);
        // 503 (Redis hỏng) đã có câu báo riêng dễ hiểu thì giữ, còn lại không lộ chi tiết kỹ thuật ra ngoài
        if (!(ex instanceof ResponseStatusException)) {
            problem.setDetail(ErrorMessage.INTERNAL_ERROR + code + ".");
        }
        problem.setProperty("error_code", code);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /** Ghi lỗi bất ngờ và trả về mã lỗi. GlobalExceptionHandler viết đè hàm này để ghi vào database. */
    protected String recordError(Exception ex, UserHeader user, String method, String path) {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Địa chỉ máy đang gọi, dùng để đếm số lần gõ sai mật khẩu.
     *
     * Không tự đọc header X-Forwarded-For, vì header đó do người gửi viết: mỗi lần bịa một địa chỉ khác là
     * bộ đếm không bao giờ đủ. Khi đứng sau proxy thì bật server.forward-headers-strategy=native, Tomcat sẽ tự lo.
     */
    protected String getClientIp(HttpServletRequest request) {
        return request == null || request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private static ProblemDetail toProblem(Exception ex) {
        if (ex instanceof ResponseStatusException rse) {
            // Dùng luôn body có sẵn để giữ các thông tin gắn thêm, ví dụ danh sách món thiếu hàng ("shortages")
            ProblemDetail problem = rse.getBody();
            problem.setDetail(rse.getReason() != null ? rse.getReason() : rse.getMessage());
            return problem;
        }
        if (ex instanceof MethodArgumentNotValidException manve) {
            FieldError error = manve.getBindingResult().getFieldError();
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    error == null ? ErrorMessage.INVALID_DATA : toFieldMessage(error));
        }
        if (ex instanceof HttpMessageNotReadableException || ex instanceof MethodArgumentTypeMismatchException) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ErrorMessage.INVALID_DATA);
        }
        if (ex instanceof DataIntegrityViolationException || ex instanceof PessimisticLockingFailureException) {
            // Database từ chối vì trái luật (trùng mã, sai tiền) hoặc hai người khoá nhau: bảo người dùng tải lại
            log.warn("Database rejected the change", ex);
            return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ErrorMessage.DATA_CONFLICT);
        }
        if (ex instanceof ErrorResponse er) {
            HttpStatusCode status = er.getStatusCode();
            return ProblemDetail.forStatusAndDetail(status,
                    status.is4xxClientError() ? ErrorMessage.INVALID_REQUEST : ex.getMessage());
        }
        return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /** products[0].productQuantity + "Số lượng phải lớn hơn 0" -> "Dòng 1: Số lượng phải lớn hơn 0". */
    private static String toFieldMessage(FieldError error) {
        Matcher matcher = LINE_FIELD.matcher(error.getField());
        return matcher.find()
                ? "Dòng " + (Integer.parseInt(matcher.group(1)) + 1) + ": " + error.getDefaultMessage()
                : error.getDefaultMessage();
    }
}
