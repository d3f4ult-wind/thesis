package com.thesis.backend.repository.errorlog;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.thesis.backend.entity.errorlog.ErrorLog;

/** Các câu truy vấn trên nhật ký lỗi. */
public interface ErrorLogRepository extends JpaRepository<ErrorLog, UUID>, JpaSpecificationExecutor<ErrorLog> {
    @Override
    @EntityGraph(attributePaths = "account")
    Page<ErrorLog> findAll(Specification<ErrorLog> specification, Pageable pageable);
}
