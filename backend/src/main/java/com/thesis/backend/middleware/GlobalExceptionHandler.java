package com.thesis.backend.middleware;

import java.util.UUID;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.thesis.backend.service.errorlog.ErrorLogService;
import com.thesis.backend.service.errorlog.ErrorLogService.ErrorLogServiceExtension;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Nơi DUY NHẤT bắt mọi lỗi của mọi API. Service chỉ cần ném lỗi, không tự bắt rồi tự trả lời,
 * nên câu báo lỗi ở đâu cũng cùng một kiểu.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends BaseController {
    private final ErrorLogService _errorLogService;

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAllExceptions(Exception ex) {
        return handleException(ex);
    }

    @Override
    protected String recordError(Exception ex, UserHeader user, String method, String path) {
        String code = ErrorLogServiceExtension.createCode();
        try {
            _errorLogService.create(code, user.getId().isBlank() ? null : UUID.fromString(user.getId()), method, path,
                    ex);
        } catch (RuntimeException e) {
            // Database hỏng thì ghi nhật ký cũng hỏng. Vẫn trả mã lỗi cho người dùng, chi tiết nằm ở file log
            log.error("Cannot save error log {}", code, e);
        }
        return code;
    }
}
