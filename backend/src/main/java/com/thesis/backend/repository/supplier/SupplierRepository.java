package com.thesis.backend.repository.supplier;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.supplier.Supplier;

/** Các câu truy vấn trên bảng nhà phân phối. */
public interface SupplierRepository extends JpaRepository<Supplier, UUID> {
    Optional<Supplier> findByIdAndShopId(UUID id, UUID shopId);

    /** Đang hợp tác đứng trước, đã ngừng đứng sau, trong mỗi nhóm xếp theo tên. */
    List<Supplier> findByShopIdOrderByIsActiveDescNameAsc(UUID shopId);
}
