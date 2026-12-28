package com.thesis.backend.entity.product;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

/** Khoá chính gồm hai cột (sản phẩm, thuộc tính), nên mỗi biến thể chỉ có một giá trị cho mỗi thuộc tính. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductAttributeLinkId implements Serializable {
    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "attribute_id", nullable = false)
    private UUID attributeId;
}
