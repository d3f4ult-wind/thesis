package com.thesis.backend.repository.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.ProductCategory;

/** Đọc ghi danh mục. */
public interface ProductCategoryRepository extends JpaRepository<ProductCategory, UUID> {
    Optional<ProductCategory> findByIdAndShopId(UUID id, UUID shopId);

    List<ProductCategory> findByShopIdOrderByName(UUID shopId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ProductCategory e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);
}
