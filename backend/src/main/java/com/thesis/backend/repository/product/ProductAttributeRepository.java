package com.thesis.backend.repository.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.ProductAttribute;

/** Đọc ghi thuộc tính sản phẩm. */
public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, UUID> {
    Optional<ProductAttribute> findByIdAndProductId(UUID id, UUID productId);

    List<ProductAttribute> findByProductIdOrderByCreatedAt(UUID productId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ProductAttribute e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);
}
