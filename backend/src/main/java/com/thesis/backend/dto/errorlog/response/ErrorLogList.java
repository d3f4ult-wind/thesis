package com.thesis.backend.dto.errorlog.response;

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
/** Kết quả trang Nhật ký lỗi: danh sách + số lỗi chưa xử lý. */
public record ErrorLogList(long unresolvedCount, List<ErrorLogSummary> items) {
}
