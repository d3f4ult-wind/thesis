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

/**
 * SINH MÃ TỰ ĐỘNG: DH000001 (đơn hàng), SP000001 (sản phẩm), PN000001 (phiếu nhập). Mỗi cửa hàng đánh số riêng.
 *
 * Hai người bấm lưu cùng lúc mà cùng đếm "đang có 5 đơn" thì cả hai đều ra DH000006. Nên trước khi đếm phải giữ khoá
 * (pg_advisory_xact_lock) theo tên bảng + cửa hàng: người thứ hai chờ người thứ nhất lưu xong mới đếm.
 */
@Service
@RequiredArgsConstructor
public class CodeService {
    /** Khoá này tự nhả khi gói lệnh kết thúc, kể cả khi lỗi, nên không sợ quên mở. */
    private static final String LOCK_SQL = """
            SELECT CAST(pg_advisory_xact_lock(hashtextextended(:lockKey, 0)) AS TEXT)
            """;

    /** Lấy các số nhỏ nhất chưa ai dùng, từ 1 trở lên. LPAD chèn số 0 cho đủ 6 chữ số: 12 -> 000012. */
    private static final String GENERATE_SQL = """
            SELECT :prefix || LPAD(CAST(n AS TEXT), 6, '0')
            FROM generate_series(1, LEAST(999999,
                    (SELECT COUNT(*) FROM %1$s WHERE shop_id = :shopId AND code LIKE :prefix || '%%') + :count)) AS n
            WHERE NOT EXISTS (
                SELECT 1 FROM %1$s e
                WHERE e.shop_id = :shopId AND e.code = :prefix || LPAD(CAST(n AS TEXT), 6, '0'))
            ORDER BY n
            LIMIT :count
            """;

    private final EntityManager _entityManager;

    /**
     * Sinh một loạt mã.
     *
     * Cú pháp: Propagation.MANDATORY = bắt buộc phải gọi từ trong một gói lệnh có sẵn. Gọi ngoài gói lệnh thì khoá
     * nhả ra ngay sau câu đếm, hai người vẫn trùng mã.
     *
     * @throws ResponseStatusException 409 khi đã dùng hết 999.999 mã
     */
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
