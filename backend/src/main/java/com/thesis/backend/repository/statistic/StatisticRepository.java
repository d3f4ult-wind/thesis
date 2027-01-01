package com.thesis.backend.repository.statistic;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.sale.SaleOrder;

public interface StatisticRepository extends Repository<SaleOrder, UUID> {
    String LINE = """
            WITH paid_line AS (
                SELECT o.id AS order_id, o.account_id, o.discount AS order_discount,
                    o.paid_amount,
                    o.created_at AT TIME ZONE 'Asia/Ho_Chi_Minh' AS sold_at,
                    p.product_id, p.product_code, p.product_name, p.product_quantity AS quantity,
                    p.product_discount AS line_discount,
                    p.product_cost_price * p.product_quantity AS cost,
                    p.product_sale_price * p.product_quantity - p.product_discount AS amount,
                    ROW_NUMBER() OVER (PARTITION BY o.id ORDER BY p.sort_order, p.id) AS line_index,
                    COUNT(*) OVER (PARTITION BY o.id) AS line_count
                FROM sale_order o
                JOIN sale_order_product p ON p.sale_order_id = o.id
                WHERE o.shop_id = :shopId AND o.status = 1 AND o.created_at >= :from AND o.created_at < :to
            ), running_line AS (
                SELECT l.*,
                    SUM(l.amount) OVER (PARTITION BY l.order_id) AS order_amount,
                    SUM(l.amount) OVER (PARTITION BY l.order_id ORDER BY l.line_index) AS running_amount
                FROM paid_line l
            ), shared_line AS (
                SELECT l.*,
                    CASE WHEN l.order_amount > 0
                        THEN ROUND(l.order_discount * l.running_amount / l.order_amount)
                            - ROUND(l.order_discount * (l.running_amount - l.amount) / l.order_amount)
                        ELSE ROUND(CAST(l.order_discount AS NUMERIC) * l.line_index / l.line_count)
                            - ROUND(CAST(l.order_discount AS NUMERIC) * (l.line_index - 1) / l.line_count)
                    END AS shared_discount,
                    CASE WHEN l.order_amount > 0
                        THEN ROUND(l.paid_amount * l.running_amount / l.order_amount)
                            - ROUND(l.paid_amount * (l.running_amount - l.amount) / l.order_amount)
                        ELSE ROUND(CAST(l.paid_amount AS NUMERIC) * l.line_index / l.line_count)
                            - ROUND(CAST(l.paid_amount AS NUMERIC) * (l.line_index - 1) / l.line_count)
                    END AS revenue
                FROM running_line l
            ), line AS (
                SELECT l.*, l.line_discount + l.shared_discount AS discount
                FROM shared_line l
            )
            """;

    String TOTAL = """
            COUNT(DISTINCT l.order_id) AS "orderCount",
            CAST(COALESCE(SUM(l.quantity), 0) AS BIGINT) AS "quantity",
            CAST(COALESCE(SUM(l.revenue), 0) AS BIGINT) AS "revenue",
            CAST(COALESCE(SUM(l.cost), 0) AS BIGINT) AS "cost",
            CAST(COALESCE(SUM(l.revenue - l.cost), 0) AS BIGINT) AS "profit",
            CAST(COALESCE(SUM(l.discount), 0) AS BIGINT) AS "discount"
            """;

    String PRODUCT_LINE = """
            FROM line l
            LEFT JOIN product p ON p.id = l.product_id
            LEFT JOIN product_unit u ON u.id = p.unit_id
            WHERE LOWER(COALESCE(p.code, l.product_code)) LIKE :keyword
                OR LOWER(COALESCE(p.name, l.product_name)) LIKE :keyword
            GROUP BY p.id, COALESCE(p.code, l.product_code), u.name
            """;

    String STOCK_ALERT = """
            FROM product p
            LEFT JOIN product_unit u ON u.id = p.unit_id
            LEFT JOIN (
                SELECT s.product_id, SUM(s.amount) AS amount
                FROM stock s
                WHERE s.shop_id = :shopId
                GROUP BY s.product_id
            ) s ON s.product_id = p.id
            WHERE p.shop_id = :shopId AND p.has_stock
                AND (LOWER(p.code) LIKE :keyword OR LOWER(p.name) LIKE :keyword)
                AND (COALESCE(s.amount, 0) <= 0 OR s.amount < p.min_stock OR s.amount > p.max_stock)
            """;

    interface TotalRow {
        Long getOrderCount();

        Long getQuantity();

        Long getRevenue();

        Long getCost();

        Long getProfit();

        Long getDiscount();
    }

    interface DetailRow extends TotalRow {
        String getStartDate();
    }

    interface StatusRow {
        Integer getStatus();

        Long getOrderCount();
    }

    interface ProductRow extends TotalRow {
        UUID getProductId();

        String getProductCode();

        String getProductName();

        String getUnitName();
    }

    interface CategoryRow extends TotalRow {
        UUID getCategoryId();

        String getCategoryName();

        Boolean getDeleted();
    }

    interface AccountRow extends TotalRow {
        String getAccountName();

        String getAccountPhone();
    }

    interface TimeRow {
        Integer getWeekday();

        Integer getHour();

        Long getOrderCount();

        Long getRevenue();
    }

    interface StockAlertRow {
        UUID getProductId();

        String getProductCode();

        String getProductName();

        String getUnitName();

        Boolean getHasStock();

        Long getStock();

        Long getMinStock();

        Long getMaxStock();
    }

    @Query(value = LINE + "SELECT " + TOTAL + "FROM line l", nativeQuery = true)
    TotalRow getTotal(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + "SELECT TO_CHAR(DATE_TRUNC(:unit, l.sold_at), 'YYYY-MM-DD') AS \"startDate\", " + TOTAL
            + "FROM line l GROUP BY 1 ORDER BY 1", nativeQuery = true)
    List<DetailRow> getDetails(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to, @Param("unit") String unit);

    @Query(value = """
            SELECT o.status AS "status", COUNT(*) AS "orderCount"
            FROM sale_order o
            WHERE o.shop_id = :shopId AND o.created_at >= :from AND o.created_at < :to
            GROUP BY o.status
            """, nativeQuery = true)
    List<StatusRow> getStatuses(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + """
            SELECT p.id AS "productId", COALESCE(p.code, l.product_code) AS "productCode",
                MAX(COALESCE(p.name, l.product_name)) AS "productName", u.name AS "unitName",
            """ + TOTAL + PRODUCT_LINE + """
            ORDER BY CASE CAST(:sort AS TEXT)
                WHEN 'order_count' THEN COUNT(DISTINCT l.order_id)
                WHEN 'quantity' THEN SUM(l.quantity)
                WHEN 'profit' THEN SUM(l.revenue - l.cost)
                WHEN 'margin' THEN SUM(l.revenue - l.cost) / NULLIF(GREATEST(SUM(l.revenue), 0), 0)
                ELSE SUM(l.revenue)
            END * CAST(:direction AS INTEGER) NULLS LAST, COALESCE(p.code, l.product_code), p.id
            """, countQuery = LINE + "SELECT COUNT(*) FROM (SELECT 1 " + PRODUCT_LINE + ") t", nativeQuery = true)
    Page<ProductRow> searchProducts(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to, @Param("keyword") String keyword, @Param("sort") String sort,
            @Param("direction") int direction, Pageable pageable);

    @Query(value = LINE + """
            SELECT c.id AS "categoryId", c.name AS "categoryName", p.id IS NULL AS "deleted",
            """ + TOTAL + """
            FROM line l
            LEFT JOIN product p ON p.id = l.product_id
            LEFT JOIN product_category c ON c.id = p.product_category_id
            GROUP BY c.id, c.name, p.id IS NULL
            ORDER BY SUM(l.revenue) DESC, c.name
            """, nativeQuery = true)
    List<CategoryRow> getCategories(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + "SELECT a.name AS \"accountName\", a.phone AS \"accountPhone\", " + TOTAL + """
            FROM line l
            JOIN account a ON a.id = l.account_id
            GROUP BY a.id, a.name, a.phone
            ORDER BY SUM(l.revenue) DESC, a.phone
            """, nativeQuery = true)
    List<AccountRow> getAccounts(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + """
            SELECT CAST(EXTRACT(ISODOW FROM l.sold_at) AS INTEGER) AS "weekday",
                CAST(EXTRACT(HOUR FROM l.sold_at) AS INTEGER) AS "hour",
                COUNT(DISTINCT l.order_id) AS "orderCount", CAST(SUM(l.revenue) AS BIGINT) AS "revenue"
            FROM line l
            GROUP BY 1, 2
            """, nativeQuery = true)
    List<TimeRow> getTimes(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = """
            SELECT p.id AS "productId", p.code AS "productCode", p.name AS "productName", u.name AS "unitName",
                p.has_stock AS "hasStock", CAST(COALESCE(s.amount, 0) AS BIGINT) AS "stock",
                p.min_stock AS "minStock", p.max_stock AS "maxStock"
            """ + STOCK_ALERT + """
            ORDER BY CASE WHEN COALESCE(s.amount, 0) <= 0 THEN 0 WHEN s.amount < p.min_stock THEN 1 ELSE 2 END,
                COALESCE(s.amount, 0), p.code
            """, countQuery = "SELECT COUNT(*) " + STOCK_ALERT, nativeQuery = true)
    Page<StockAlertRow> searchStockAlerts(@Param("shopId") UUID shopId, @Param("keyword") String keyword,
            Pageable pageable);
}
