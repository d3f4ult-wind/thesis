package com.thesis.backend.entity.account;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

/**
 * ENTITY "Tài khoản" – bảng account (bộ khung V0001 + cột thêm ở V0003__extend_account_for_shop.sql).
 *
 * Thay cho AppUser của dự án gốc (REFACTOR.md mục 4). Khác biệt:
 *   - Khoá chính UUID (bộ khung, lưu CHAR(36) trên MySQL), đăng nhập bằng SỐ ĐIỆN THOẠI thay cho tên đăng nhập (R08).
 *   - Vai trò lưu dạng chuỗi bit role_code ("100"/"010"/"001") – đổi qua lại bằng role() / changeRole() (R09).
 * Theo D15: mỗi người một tài khoản, có vai trò và PIN để đổi người nhanh trên máy chung.
 * Ví dụ dòng: phone 0900000002, tên hiển thị "Mẹ", role_code "010" (OWNER), PIN đã băm, seller_id 2 ("Mẹ").
 */
// @DynamicUpdate (25/12/2026): câu UPDATE chỉ gồm các cột thật sự thay đổi. Nhờ vậy ADMIN sửa tên đúng lúc người dùng đang đổi
// mật khẩu thì hai việc không ghi đè lên nhau.
@DynamicUpdate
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
    // (refactor – MySQL) Lưu UUID dạng CHUỖI 36 ký tự (cột CHAR(36), V0001) cho dễ đọc khi mở bảng.
    // Không có dòng này Hibernate lưu UUID trên MySQL dạng BINARY(16) – không khớp kiểu cột.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", updatable = false, nullable = false, length = 36)
    private UUID id;

    @Column(name = "phone", nullable = false, unique = true, length = 20)
    private String phone;

    @Column(name = "pw_hashed", nullable = false, length = 255)
    private String pwHashed;

    @Column(name = "role_code", nullable = false, length = 32)
    private String roleCode;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    // ===== Các cột thêm cho cửa hàng (V0003) =====

    /** Tên hiển thị trên màn hình và trên đơn hàng, ví dụ "Mẹ". */
    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    /** PIN 4–6 số ĐÃ BĂM (BCrypt) để đổi người nhanh trên máy chung. null = chưa đặt (ADMIN luôn null). */
    @Column(name = "pin_hashed", length = 255)
    private String pinHashed;

    /**
     * Người bán tương ứng (bảng seller) – đơn hàng ghi người bán theo cột này. ADMIN không bán hàng nên null.
     * Lưu dạng số id (không dùng @ManyToOne) vì seller thuộc feature khác (quy tắc D13).
     */
    @Column(name = "seller_id")
    private Long sellerId;

    /**
     * Số phiên bản đăng nhập (25/12/2026 – V0007). Ghi vào token lúc đăng nhập; token mang số cũ thì bị từ chối.
     * Tăng số này = đăng xuất tài khoản khỏi mọi máy (xem revokeSessions).
     */
    @Builder.Default
    @Column(name = "session_version", nullable = false)
    private Integer sessionVersion = 0;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Builder.Default
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    /**
     * Vai trò dạng enum (đọc từ role_code). Đặt tên role() (không phải getRole()) để JPA / Jackson
     * không hiểu nhầm là một cột / thuộc tính riêng.
     *
     * @return vai trò, hoặc null nếu role_code không hợp lệ
     */
    public Role role() {
        return Role.fromCode(roleCode);
    }

    /** Đổi vai trò: ghi mã bit tương ứng vào role_code. */
    public void changeRole(Role role) {
        this.roleCode = role.code();
    }

    /**
     * Đăng xuất tài khoản này khỏi MỌI máy (25/12/2026). Gọi khi đổi / đặt lại mật khẩu, PIN và khi khoá tài khoản.
     *
     * Ví dụ: Mẹ đăng nhập ở điện thoại và máy tính lúc số phiên bản là 3. Mẹ đổi mật khẩu -> số thành 4 -> token số 3 trên cả
     *        hai máy không khớp nữa, phải đăng nhập lại bằng mật khẩu mới.
     */
    public void revokeSessions() {
        this.sessionVersion = this.sessionVersion + 1;
    }

    /** Tài khoản còn hoạt động không (is_active = TRUE). Viết riêng vì isActive là Boolean, có thể null. */
    public boolean active() {
        return Boolean.TRUE.equals(isActive);
    }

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
