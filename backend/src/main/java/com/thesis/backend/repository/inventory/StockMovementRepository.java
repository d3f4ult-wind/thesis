package com.thesis.backend.repository.inventory;

import com.thesis.backend.entity.inventory.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** REPOSITORY sổ kho (bảng stock_movement). Chỉ module inventory dùng. */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    /**
     * 100 dòng sổ kho gần nhất của một sản phẩm, mới nhất lên đầu.
     * Spring tự hiểu tên hàm: "Top100" = LIMIT 100, "ByProductId" = WHERE product_id = ?,
     * "OrderByIdDesc" = ORDER BY id DESC.
     */
    List<StockMovement> findTop100ByProductIdOrderByIdDesc(Long productId);
}
