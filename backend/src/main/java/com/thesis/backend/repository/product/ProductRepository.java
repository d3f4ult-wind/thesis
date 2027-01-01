package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.Product;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @Query("SELECT p.imageUrl FROM Product p WHERE p.imageUrl IN :paths")
    Set<String> findUsedImageUrls(@Param("paths") Collection<String> paths);

    @Override
    @EntityGraph(attributePaths = "unit")
    Page<Product> findAll(Specification<Product> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "unit", "productCategory", "parent" })
    List<Product> findAll(Specification<Product> specification, Sort sort);

    Optional<Product> findByIdAndShopId(UUID id, UUID shopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.shop.id = :shopId")
    Optional<Product> findForUpdate(@Param("id") UUID id, @Param("shopId") UUID shopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids AND p.shop.id = :shopId ORDER BY p.id")
    List<Product> findAllForUpdate(@Param("ids") Collection<UUID> ids, @Param("shopId") UUID shopId);

    List<Product> findByParentIdOrderByCreatedAt(UUID parentId);

    boolean existsByParentId(UUID parentId);

    List<Product> findByIdInAndShopId(Collection<UUID> ids, UUID shopId);

    boolean existsByParentIdInAndIdNotIn(Collection<UUID> parentIds, Collection<UUID> ids);

    List<Product> findByShopIdAndCodeIn(UUID shopId, Collection<String> codes);

    @Query("SELECT p.id FROM Product p WHERE p.shop.id = :shopId AND p.code IN :codes")
    Set<UUID> findIdsByCodes(@Param("shopId") UUID shopId, @Param("codes") Collection<String> codes);

    boolean existsByShopIdAndCodeIn(UUID shopId, Collection<String> codes);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Product e WHERE e.id = :id")
    void deleteDirectly(@Param("id") UUID id);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Product e WHERE e.id IN :ids")
    void deleteAllDirectly(@Param("ids") Collection<UUID> ids);
}
