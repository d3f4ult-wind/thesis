package com.thesis.backend.service.code;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.entity.HasCode;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CodeService {
    private static final String LOCK_SQL = """
            SELECT CAST(pg_advisory_xact_lock(hashtextextended(:lockKey, 0)) AS TEXT)
            """;

    private static final String GENERATE_SQL = """
            SELECT :prefix || LPAD(CAST(n AS TEXT), 6, '0')
            FROM generate_series(0, LEAST(999999,
                    (SELECT COUNT(*) FROM %1$s WHERE shop_id = :shopId AND code LIKE :prefix || '%%') + :count - 1)) AS n
            WHERE NOT EXISTS (
                SELECT 1 FROM %1$s e
                WHERE e.shop_id = :shopId AND e.code = :prefix || LPAD(CAST(n AS TEXT), 6, '0'))
            ORDER BY n
            LIMIT :count
            """;

    private final EntityManager _entityManager;

    @Transactional(propagation = Propagation.MANDATORY)
    public <T extends HasCode> List<String> generate(Class<T> entityClass, UUID shopId, String prefix, int count) {
        if (count < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.CODE_INVALID_COUNT);
        }

        String table = entityClass.getAnnotation(Table.class).name();

        _entityManager.createNativeQuery(LOCK_SQL, String.class)
                .setParameter("lockKey", table + ":" + shopId)
                .getSingleResult();

        @SuppressWarnings("unchecked")
        List<String> codes = _entityManager.createNativeQuery(GENERATE_SQL.formatted(table), String.class)
                .setParameter("prefix", prefix)
                .setParameter("shopId", shopId)
                .setParameter("count", count)
                .getResultList();

        if (codes.size() < count) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.CODE_NOT_ENOUGH);
        }

        return codes;
    }
}
