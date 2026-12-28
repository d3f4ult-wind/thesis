package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.product.ProductAttributeLink;
import com.thesis.backend.entity.product.ProductAttributeLinkId;

/** Đọc ghi bảng nối biến thể với giá trị thuộc tính. */
public interface ProductAttributeLinkRepository extends JpaRepository<ProductAttributeLink, ProductAttributeLinkId> {
    List<ProductAttributeLink> findByIdProductIdIn(Collection<UUID> productIds);
}
