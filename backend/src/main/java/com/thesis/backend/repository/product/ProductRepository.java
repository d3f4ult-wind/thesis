package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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

import com.thesis.backend.entity.product.Product;

import jakarta.persistence.LockModeType;

/** Các câu truy vấn trên bảng sản phẩm. Không có hàm xoá: sản phẩm chỉ ngừng kinh doanh. */
public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @Query("SELECT p.imageUrl FROM Product p WHERE p.imageUrl IN :paths")
    Set<String> findUsedImageUrls(@Param("paths") Collection<String> paths);

    @Override
    @EntityGraph(attributePaths = "supplier")
    Page<Product> findAll(Specification<Product> specification, Pageable pageable);

    Optional<Product> findByIdAndShopId(UUID id, UUID shopId);

    /** SELECT ... FOR UPDATE: đọc và khoá sản phẩm. Phải gọi trước khi đọc tồn để bán, nhập hay kiểm kê. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.shop.id = :shopId")
    Optional<Product> findForUpdate(@Param("id") UUID id, @Param("shopId") UUID shopId);

    /** Khoá nhiều sản phẩm, luôn theo thứ tự id. Ai cũng khoá cùng một thứ tự thì không ai chờ nhau mãi. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids AND p.shop.id = :shopId ORDER BY p.id")
    List<Product> findAllForUpdate(@Param("ids") Collection<UUID> ids, @Param("shopId") UUID shopId);

    List<Product> findByParentIdOrderByCreatedAt(UUID parentId);

    List<Product> findByParentIdIn(Collection<UUID> parentIds);

    boolean existsByShopId(UUID shopId);

    List<Product> findByShopIdAndCodeIn(UUID shopId, Collection<String> codes);

    @Query("SELECT p.id FROM Product p WHERE p.shop.id = :shopId AND p.code IN :codes")
    Set<UUID> findIdsByCodes(@Param("shopId") UUID shopId, @Param("codes") Collection<String> codes);

    boolean existsByShopIdAndCodeIn(UUID shopId, Collection<String> codes);
}
