package com.thesis.backend.repository.history;

import java.util.Collection;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.history.ActionHistory;

public interface ActionHistoryRepository
        extends JpaRepository<ActionHistory, UUID>, JpaSpecificationExecutor<ActionHistory> {
    @Override
    @EntityGraph(attributePaths = "account")
    Page<ActionHistory> findAll(Specification<ActionHistory> specification, Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM ActionHistory e WHERE e.shop.id = :shopId AND e.id IN :ids")
    int deleteAllDirectly(@Param("shopId") UUID shopId, @Param("ids") Collection<UUID> ids);
}
