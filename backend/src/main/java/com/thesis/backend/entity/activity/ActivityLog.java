package com.thesis.backend.entity.activity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * ENTITY "Một dòng nhật ký thao tác" – bảng activity_log (V0007, thêm 25/12/2026).
 *
 * Ví dụ: 25/12/2026 10:02 – Mẹ – PAYMENT_COLLECT – đơn HD261225-00146 – "Khách đã trả 200.000 đ → 300.000 đ" – IP 192.168.1.7
 *
 * Mọi cột đều có updatable = false: Hibernate không bao giờ sinh câu UPDATE cho bảng này, dòng đã ghi thì giữ nguyên.
 */
@Entity
@Table(name = "activity_log")
@Getter
@Setter
@NoArgsConstructor
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Tài khoản đã làm, null nếu chưa đăng nhập. Lưu UUID dạng chuỗi 36 ký tự như bảng account. */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36, updatable = false)
    private UUID accountId;

    /** Tên hiển thị của người đó lúc làm (chép lại, không đổi theo khi tài khoản đổi tên). */
    @Column(nullable = false, length = 50, updatable = false)
    private String actorName;

    /** @Enumerated(STRING): lưu tên hằng ("ORDER_CANCEL") chứ không lưu số thứ tự, để mở bảng ra đọc được. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private ActivityAction action;

    /** Loại đối tượng bị tác động: SALES_ORDER, STOCK_RECEIPT, PRODUCT, ACCOUNT. */
    @Column(length = 30, updatable = false)
    private String refType;

    /** Id của đối tượng, để dạng chữ vì id đơn là số còn id tài khoản là UUID. */
    @Column(length = 36, updatable = false)
    private String refId;

    /** Tên cho người đọc: mã đơn, mã phiếu, tên sản phẩm, tên tài khoản. */
    @Column(length = 200, updatable = false)
    private String refLabel;

    @Column(length = 500, updatable = false)
    private String detail;

    @Column(length = 45, updatable = false)
    private String ipAddress;
}
