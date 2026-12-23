package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.Product;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    @Query("SELECT p.imageUrl FROM Product p WHERE p.imageUrl IN :paths")
    Set<String> findUsedImageUrls(@Param("paths") Collection<String> paths);
}
