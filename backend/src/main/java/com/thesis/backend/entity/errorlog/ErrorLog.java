package com.thesis.backend.entity.errorlog;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thesis.backend.entity.account.Account;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một lỗi bất ngờ của hệ thống (lỗi 500), ghi lại cho quản trị viên tra.
 * Người dùng chỉ thấy mã lỗi ngắn, không thấy chi tiết kỹ thuật.
 */
@Entity
@Table(name = "error_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Mã đọc qua điện thoại được, ví dụ E-7K2M9P. Không dùng chữ dễ nhầm như 0 với O, 1 với I. */
    @Column(name = "code", nullable = false, updatable = false, unique = true, length = 16)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", updatable = false, foreignKey = @ForeignKey(name = "fk_error_log_account"))
    private Account account;

    @Column(name = "method", nullable = false, updatable = false, length = 10)
    private String method;

    @Column(name = "path", nullable = false, updatable = false, length = 255)
    private String path;

    @Column(name = "error_type", nullable = false, updatable = false, length = 255)
    private String errorType;

    @Column(name = "message", updatable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "stack_trace", updatable = false, columnDefinition = "TEXT")
    private String stackTrace;

    /** Có giá trị = quản trị viên đã bấm "Đã xử lý". */
    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
