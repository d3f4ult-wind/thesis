package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.ProductAttributeValue;

/** Đọc ghi giá trị của thuộc tính. */
public interface ProductAttributeValueRepository extends JpaRepository<ProductAttributeValue, UUID> {
    Optional<ProductAttributeValue> findByIdAndAttributeId(UUID id, UUID attributeId);

    @Query("SELECT v FROM ProductAttributeValue v JOIN FETCH v.attribute a WHERE a.product.id = :productId ORDER BY a.createdAt, v.createdAt")
    List<ProductAttributeValue> findByProductId(@Param("productId") UUID productId);

    @Query("SELECT v FROM ProductAttributeValue v JOIN FETCH v.attribute a WHERE v.id IN :ids ORDER BY a.createdAt")
    List<ProductAttributeValue> findByIds(@Param("ids") Collection<UUID> ids);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ProductAttributeValue e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);
}
