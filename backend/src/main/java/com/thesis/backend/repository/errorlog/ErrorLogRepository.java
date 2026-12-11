package com.thesis.backend.repository.errorlog;

import com.thesis.backend.entity.errorlog.ErrorLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Truy vấn bảng error_log. Spring Data JPA tự sinh câu SQL từ TÊN HÀM:
 *   findTop200ByOrderByIdDesc  -> SELECT ... ORDER BY id DESC LIMIT 200
 *   findTop200ByResolvedFalseOrderByIdDesc -> ... WHERE resolved = false ORDER BY id DESC LIMIT 200
 *   countByResolvedFalse -> SELECT COUNT(*) ... WHERE resolved = false
 */
public interface ErrorLogRepository extends JpaRepository<ErrorLog, Long> {

    List<ErrorLog> findTop200ByOrderByIdDesc();

    List<ErrorLog> findTop200ByResolvedFalseOrderByIdDesc();

    long countByResolvedFalse();

    boolean existsByErrorCode(String errorCode);
}
