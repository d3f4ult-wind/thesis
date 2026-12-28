package com.thesis.backend.repository.stock;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.thesis.backend.entity.stock.StockReceipt;

/** Các câu truy vấn trên bảng phiếu nhập hàng. */
public interface StockReceiptRepository
        extends JpaRepository<StockReceipt, UUID>, JpaSpecificationExecutor<StockReceipt> {
    @Override
    @EntityGraph(attributePaths = { "account", "supplier" })
    Page<StockReceipt> findAll(Specification<StockReceipt> specification, Pageable pageable);

    @EntityGraph(attributePaths = { "account", "supplier" })
    Optional<StockReceipt> findByIdAndShopId(UUID id, UUID shopId);

    /** Tìm phiếu đã lưu của lần gõ này, để bấm Lưu lần hai không cộng kho thêm lần nữa. */
    @EntityGraph(attributePaths = { "account", "supplier" })
    Optional<StockReceipt> findByShopIdAndClientRequestId(UUID shopId, UUID clientRequestId);
}
