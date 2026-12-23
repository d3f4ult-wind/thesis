package com.thesis.backend.repository.shop;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.thesis.backend.entity.shop.Shop;

public interface ShopRepository extends JpaRepository<Shop, UUID>, JpaSpecificationExecutor<Shop> {
    @Override
    @EntityGraph(attributePaths = "owner")
    Page<Shop> findAll(Specification<Shop> specification, Pageable pageable);
}
