package com.thesis.backend.repository.history;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.thesis.backend.entity.history.ActionHistory;

/** Các câu truy vấn trên nhật ký thao tác. Chỉ có đọc và thêm. Có gọi hàm xoá thì database cũng từ chối (V0016). */
public interface ActionHistoryRepository
        extends JpaRepository<ActionHistory, UUID>, JpaSpecificationExecutor<ActionHistory> {
    @Override
    @EntityGraph(attributePaths = { "account", "shop" })
    Page<ActionHistory> findAll(Specification<ActionHistory> specification, Pageable pageable);
}
