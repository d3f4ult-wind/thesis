package com.thesis.backend.repository.sale;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.sale.SaleOrder;

import jakarta.persistence.LockModeType;

/**
 * Các câu truy vấn trên bảng đơn hàng. Chỉ cần khai báo tên hàm, Spring Data tự viết phần thân.
 * Không có hàm xoá, vì đơn hàng không bao giờ bị xoá.
 */
public interface SaleOrderRepository extends JpaRepository<SaleOrder, UUID>, JpaSpecificationExecutor<SaleOrder> {
    // @EntityGraph: lấy luôn người bán trong cùng câu truy vấn, khỏi phải hỏi database thêm mỗi đơn một lần
    @Override
    @EntityGraph(attributePaths = "account")
    Page<SaleOrder> findAll(Specification<SaleOrder> specification, Pageable pageable);

    @EntityGraph(attributePaths = "account")
    Optional<SaleOrder> findByIdAndShopId(UUID id, UUID shopId);

    /** Tìm đơn đã lưu của một giỏ hàng, để bấm Lưu lần hai không ra đơn mới. */
    @EntityGraph(attributePaths = "account")
    Optional<SaleOrder> findByShopIdAndClientRequestId(UUID shopId, UUID clientRequestId);

    /** PESSIMISTIC_WRITE = SELECT ... FOR UPDATE: đọc và khoá dòng này tới khi gói lệnh hiện tại xong. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM SaleOrder o WHERE o.id = :id AND o.shop.id = :shopId")
    Optional<SaleOrder> findForUpdate(@Param("id") UUID id, @Param("shopId") UUID shopId);

    boolean existsByShopId(UUID shopId);
}
