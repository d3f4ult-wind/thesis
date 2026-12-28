package com.thesis.backend.entity.shop;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

/** Một cửa hàng. Mọi sản phẩm, đơn hàng, sổ kho đều thuộc về một cửa hàng. */
@Entity
@Table(name = "shop")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shop {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    // Bốn trường dưới in lên hoá đơn và sổ doanh thu S1a-HKD. Để trống thì bản in hiện dòng chấm để ghi tay.
    /** Dòng ngành hàng dưới tên quán, ví dụ "Gạch ốp lát - Thiết bị vệ sinh - Điện nước". */
    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "phone", length = 100)
    private String phone;

    /** Mã số thuế của hộ kinh doanh. */
    @Column(name = "tax_code", length = 20)
    private String taxCode;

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
