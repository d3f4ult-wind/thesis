package com.thesis.backend.repository.shop;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.shop.Shop;

public interface ShopRepository extends JpaRepository<Shop, UUID> {
}
