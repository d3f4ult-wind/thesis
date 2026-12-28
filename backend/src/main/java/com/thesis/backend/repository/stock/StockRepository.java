package com.thesis.backend.repository.stock;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.stock.Stock;
import com.thesis.backend.shared.enums.EStockType;

/** Các câu truy vấn trên sổ kho. Chỉ có đọc và thêm, không có sửa hay xoá. */
public interface StockRepository extends JpaRepository<Stock, UUID>, JpaSpecificationExecutor<Stock> {
    /** Hứng kết quả của câu cộng tồn: mỗi dòng gồm id sản phẩm và tồn. */
    interface ProductStock {
        UUID getProductId();

        BigDecimal getStock();
    }

    @Override
    @EntityGraph(attributePaths = { "product", "account" })
    Page<Stock> findAll(Specification<Stock> specification, Pageable pageable);

    List<Stock> findBySaleOrderIdAndType(UUID saleOrderId, EStockType type);

    @Query("SELECT s.product.id AS productId, SUM(s.amount) AS stock FROM Stock s WHERE s.product.id IN :productIds GROUP BY s.product.id")
    List<ProductStock> sumByProductIds(@Param("productIds") Collection<UUID> productIds);

    boolean existsByShopId(UUID shopId);
}
