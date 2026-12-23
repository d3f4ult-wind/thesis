package com.thesis.backend.repository.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.ProductUnit;

public interface ProductUnitRepository extends JpaRepository<ProductUnit, UUID> {
    Optional<ProductUnit> findByIdAndProductId(UUID id, UUID productId);

    List<ProductUnit> findByProductIdOrderByCreatedAt(UUID productId);

    boolean existsByProductIdAndParentIsNull(UUID productId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ProductUnit e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);
}
