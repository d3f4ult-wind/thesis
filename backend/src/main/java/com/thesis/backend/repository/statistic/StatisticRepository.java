package com.thesis.backend.repository.statistic;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.sale.SaleOrder;

/**
 * CÁC CÂU SQL THỐNG KÊ. Viết SQL tay vì cần cộng gộp hàng nghìn dòng ngay trong database, nhanh hơn kéo hết về Java.
 *
 * Ý tưởng chung (khối LINE ở dưới): lấy mọi dòng hàng của các đơn chưa huỷ, rồi CHIA phần giảm giá của cả đơn cho từng
 * dòng theo tỷ lệ tiền. Có chia thì mới biết từng sản phẩm, từng danh mục thật sự thu về bao nhiêu.
 * Ví dụ: đơn có gạch 300.000 và vòi sen 100.000, giảm 40.000 -> gạch chịu 30.000, vòi sen chịu 10.000.
 *
 * Cách chia để cộng lại KHÔNG lệch một đồng: phần của dòng thứ n = làm tròn(cộng dồn tới n) - làm tròn(cộng dồn tới n-1).
 * Dòng cuối tự động nhận phần còn lại.
 *
 * Các interface bên dưới (TotalRow, ProductRow...) là khuôn để Spring đổ một dòng kết quả vào: cột "orderCount" vào
 * hàm getOrderCount().
 */
public interface StatisticRepository extends Repository<SaleOrder, UUID> {
    /**
     * Từng dòng hàng của các đơn chưa huỷ (status = 1), đã chia phần giảm giá của cả đơn.
     *
     * Cú pháp: WITH ... AS (...) đặt tên cho một bảng tạm để bước sau dùng tiếp. Có bốn bước:
     *   paid_line    lấy dòng hàng, đổi giờ bán về giờ Việt Nam
     *   running_line thêm tổng tiền của đơn, và tiền cộng dồn từ dòng đầu tới dòng này
     *   shared_line  tính phần giảm giá mà dòng này phải chịu
     *   line         doanh thu của dòng = thành tiền - phần giảm giá phải chịu
     */
    String LINE = """
            WITH paid_line AS (
                SELECT o.id AS order_id, o.account_id, o.discount AS order_discount,
                    o.created_at AT TIME ZONE 'Asia/Ho_Chi_Minh' AS sold_at,
                    p.product_id, p.product_code, p.product_name, p.product_quantity AS quantity,
                    p.product_unit_name AS unit_name,
                    GREATEST(ROUND(p.product_sale_price * p.product_quantity) - p.line_total, 0) AS line_discount,
                    ROUND(p.product_cost_price * p.product_quantity) AS cost,
                    p.line_total AS amount,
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
                    END AS shared_discount
                FROM running_line l
            ), line AS (
                SELECT l.*, l.amount - l.shared_discount AS revenue,
                    l.line_discount + l.shared_discount AS discount
                FROM shared_line l
            )
            """;

    /** Các con số tổng, dùng chung cho mọi cách gộp. COALESCE(x, 0) = không có đơn nào thì trả 0 thay vì trống. */
    String TOTAL = """
            COUNT(DISTINCT l.order_id) AS "orderCount",
            COALESCE(SUM(l.quantity), 0) AS "quantity",
            CAST(COALESCE(SUM(l.revenue), 0) AS BIGINT) AS "revenue",
            CAST(COALESCE(SUM(l.cost), 0) AS BIGINT) AS "cost",
            CAST(COALESCE(SUM(l.revenue - l.cost), 0) AS BIGINT) AS "profit",
            CAST(COALESCE(SUM(l.discount), 0) AS BIGINT) AS "discount"
            """;

    /** Gộp theo sản phẩm. LEFT JOIN để món đã bị xoá hẳn ở bản cũ vẫn còn trong thống kê, lấy tên từ bản chụp ở đơn. */
    String PRODUCT_LINE = """
            FROM line l
            LEFT JOIN product p ON p.id = l.product_id
            WHERE f_search_text(COALESCE(p.code, l.product_code)) LIKE f_search_text(:keyword)
                OR f_search_text(COALESCE(p.name, l.product_name)) LIKE f_search_text(:keyword)
            GROUP BY p.id, COALESCE(p.code, l.product_code), l.unit_name
            """;

    /** Hàng hết hoặc sắp hết: đang kinh doanh, có theo dõi tồn, và tồn từ ngưỡng trở xuống. */
    String STOCK_ALERT = """
            FROM product p
            LEFT JOIN (
                SELECT s.product_id, SUM(s.amount) AS amount
                FROM stock s
                WHERE s.shop_id = :shopId
                GROUP BY s.product_id
            ) s ON s.product_id = p.id
            WHERE p.shop_id = :shopId AND p.has_stock AND p.is_active
                AND (f_search_text(p.code) LIKE f_search_text(:keyword)
                    OR f_search_text(p.name) LIKE f_search_text(:keyword))
                AND COALESCE(s.amount, 0) <= p.min_stock
            """;

    interface TotalRow {
        Long getOrderCount();

        BigDecimal getQuantity();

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

        Long getTotalAmount();

        Long getPaidAmount();
    }

    interface SlowProductRow {
        UUID getProductId();

        String getProductCode();

        String getProductName();

        String getUnitName();

        BigDecimal getStock();

        Long getStockValue();

        String getLastSoldDate();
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

        BigDecimal getStock();

        BigDecimal getMinStock();
    }

    @Query(value = LINE + "SELECT " + TOTAL + "FROM line l", nativeQuery = true)
    TotalRow getTotal(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + "SELECT TO_CHAR(DATE_TRUNC(:unit, l.sold_at), 'YYYY-MM-DD') AS \"startDate\", " + TOTAL
            + "FROM line l GROUP BY 1 ORDER BY 1", nativeQuery = true)
    List<DetailRow> getDetails(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to, @Param("unit") String unit);

    @Query(value = """
            SELECT o.status AS "status", COUNT(*) AS "orderCount",
                CAST(SUM(o.total_amount) AS BIGINT) AS "totalAmount", CAST(SUM(o.paid_amount) AS BIGINT) AS "paidAmount"
            FROM sale_order o
            WHERE o.shop_id = :shopId AND o.created_at >= :from AND o.created_at < :to
            GROUP BY o.status
            """, nativeQuery = true)
    List<StatusRow> getStatuses(@Param("shopId") UUID shopId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    @Query(value = LINE + """
            SELECT p.id AS "productId", COALESCE(p.code, l.product_code) AS "productCode",
                MAX(COALESCE(p.name, l.product_name)) AS "productName", l.unit_name AS "unitName",
            """ + TOTAL + PRODUCT_LINE + """
            ORDER BY CASE CAST(:sort AS TEXT)
                WHEN 'order_count' THEN COUNT(DISTINCT l.order_id)
                WHEN 'quantity' THEN SUM(l.quantity)
                WHEN 'profit' THEN SUM(l.revenue - l.cost)
                WHEN 'margin' THEN SUM(l.revenue - l.cost) / NULLIF(SUM(l.revenue), 0)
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
            ORDER BY SUM(l.revenue) DESC, a.name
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
            SELECT p.id AS "productId", p.code AS "productCode", p.name AS "productName", p.unit_name AS "unitName",
                COALESCE(s.amount, 0) AS "stock", p.min_stock AS "minStock"
            """ + STOCK_ALERT + """
            ORDER BY COALESCE(s.amount, 0), p.name, p.id
            """, countQuery = "SELECT COUNT(*) " + STOCK_ALERT, nativeQuery = true)
    Page<StockAlertRow> searchStockAlerts(@Param("shopId") UUID shopId, @Param("keyword") String keyword,
            Pageable pageable);

    /**
     * Hàng bán chậm: còn hàng, đang kinh doanh, mà lần bán cuối (hoặc ngày thêm vào, nếu chưa bán lần nào)
     * đã từ trước mốc thời gian đưa vào. Món chưa bán lần nào xếp lên đầu, rồi tới món lâu nhất chưa bán.
     */
    @Query(value = """
            SELECT p.id AS "productId", p.code AS "productCode", p.name AS "productName", p.unit_name AS "unitName",
                s.amount AS "stock", CAST(ROUND(s.amount * p.cost_price) AS BIGINT) AS "stockValue",
                TO_CHAR(b.last_sold_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') AS "lastSoldDate"
            FROM product p
            JOIN (
                SELECT product_id, SUM(amount) AS amount FROM stock WHERE shop_id = :shopId GROUP BY product_id
            ) s ON s.product_id = p.id AND s.amount > 0
            LEFT JOIN (
                SELECT i.product_id, MAX(o.created_at) AS last_sold_at
                FROM sale_order_product i
                JOIN sale_order o ON o.id = i.sale_order_id
                WHERE o.shop_id = :shopId AND o.status = 1
                GROUP BY i.product_id
            ) b ON b.product_id = p.id
            WHERE p.shop_id = :shopId AND p.has_stock AND p.is_active
                AND COALESCE(b.last_sold_at, p.created_at) < :before
            ORDER BY b.last_sold_at NULLS FIRST, s.amount * p.cost_price DESC, p.id
            """, nativeQuery = true)
    List<SlowProductRow> getSlowProducts(@Param("shopId") UUID shopId, @Param("before") OffsetDateTime before);
}
