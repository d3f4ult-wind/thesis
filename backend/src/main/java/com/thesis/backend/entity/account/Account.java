package com.thesis.backend.entity.account;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

/**
 * Một tài khoản đăng nhập. Người dùng đăng nhập bằng số điện thoại và mật khẩu.
 *
 * isAdmin = quản trị viên hệ thống: chỉ lo tài khoản và cửa hàng, không bán hàng, không xem doanh thu.
 * Người bán thì vai trò nằm ở bảng shop_account (xem ERole).
 */
@Entity
@Table(name = "account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "phone", nullable = false, unique = true, length = 20)
    private String phone;

    /** Tên hiện trên đơn hàng và nút đổi người: "Mẹ", "Bố", "Con gái". */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Mật khẩu đã băm bằng BCrypt. Từ chuỗi này không đoán ngược ra mật khẩu được. */
    @Column(name = "pw_hashed", nullable = false, length = 255)
    private String pwHashed;

    /** Mã PIN đã băm, dùng để đổi người nhanh trên máy chung. Quản trị viên không có PIN. */
    @Column(name = "pin_hashed", length = 255)
    private String pinHashed;

    @Column(name = "is_admin", nullable = false)
    private Boolean isAdmin;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
