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

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class BaseController {
    @Value("${app.env}")
    private String _env;

    protected HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    protected UserHeader getUserHeader() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getPrincipal() instanceof UserHeader user) ? user : new UserHeader();
    }

    protected ResponseEntity<ProblemDetail> handleException(Exception ex) {
        HttpServletRequest request = getCurrentRequest();
        UserHeader user = getUserHeader();

        String userId = user.getId().isBlank() ? "anonymous" : user.getId();
        String phone = user.getPhone();
        String method = request != null ? request.getMethod() : "UNKNOWN";
        String path = request != null ? request.getRequestURI() : "UNKNOWN";
        String ipAddress = getClientIp(request);
        String traceId = (request != null && request.getHeader("X-Trace-Id") != null)
                ? request.getHeader("X-Trace-Id")
                : UUID.randomUUID().toString().substring(0, 8);

        HttpStatusCode status = HttpStatus.INTERNAL_SERVER_ERROR;
        String detail = ex.getMessage();

        if (ex instanceof ResponseStatusException rse) {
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

        if (!status.is5xxServerError()) {
            log.warn(
                    "Request failed [{}] | UserId: {} | Phone: {} | TraceId: {} | Method: {} | Path: {} | IpAddress: {} | Message: {}",
                    status.value(), userId, phone, traceId, method, path, ipAddress, detail, ex);
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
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
        problem.setProperty("traceId", traceId);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    private String getClientIp(HttpServletRequest request) {
        if (request == null)
            return "unknown";
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank())
            return xff.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
