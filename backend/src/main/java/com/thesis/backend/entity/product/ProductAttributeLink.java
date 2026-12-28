package com.thesis.backend.entity.product;

import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

/** Nối một biến thể với giá trị của nó: "Gạch thẻ trắng" có Màu = Trắng. */
@Entity
@Table(name = "product_attribute_link")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAttributeLink {
    @EmbeddedId
    private ProductAttributeLinkId id;

    @Column(name = "value_id", nullable = false)
    private UUID valueId;
}
