package com.thesis.backend.dto.errorlog.response;

import com.thesis.backend.entity.errorlog.ErrorLog;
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

// Tách từ ErrorLogService của dự án gốc (REFACTOR.md R02).
/** Một dòng trong danh sách nhật ký (không kèm vết lỗi cho nhẹ). */
public record ErrorLogSummary(Long id, String errorCode, LocalDateTime occurredAt, String username,
                              String httpMethod, String path, String exceptionType, String message,
                              boolean resolved, LocalDateTime resolvedAt, String resolvedBy) {
    public static ErrorLogSummary from(ErrorLog e) {
        return new ErrorLogSummary(e.getId(), e.getErrorCode(), e.getOccurredAt(), e.getUsername(),
                e.getHttpMethod(), e.getPath(), e.getExceptionType(), e.getMessage(),
                e.isResolved(), e.getResolvedAt(), e.getResolvedBy());
    }
}
