package com.thesis.backend.service.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;

import com.thesis.backend.dto.product.request.ProductActiveRequest;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.stock.request.StockAdjustRequest;
import com.thesis.backend.dto.stock.request.StockReceiptCreateRequest;
import com.thesis.backend.dto.stock.request.StockReceiptProductRequest;
import com.thesis.backend.dto.stock.request.StockSearchRequest;
import com.thesis.backend.dto.stock.response.StockReceiptResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.service.sale.SaleOrderService;
import com.thesis.backend.shared.filter.TableFilterRequest;
import com.thesis.backend.support.DatabaseTest;

/** Nhập hàng, kiểm kê và sổ kho. */
class StockServiceTest extends DatabaseTest {
    @Autowired
    private StockService _stockService;
    @Autowired
    private StockReceiptService _stockReceiptService;
    @Autowired
    private SaleOrderService _saleOrderService;

    private TestShop _shop;
    private ProductResponse _tile;
    private ProductResponse _shower;

    @BeforeEach
    void setUp() {
        _shop = createShop();
        _tile = createProduct(_shop, "Gạch lát nền", 180_000, 140_000, "20.5");
        _shower = createProduct(_shop, "Vòi sen", 500_000, 380_000, "5");
    }

    private static StockReceiptProductRequest receiptLine(ProductResponse product, String quantity, long costPrice) {
        StockReceiptProductRequest line = new StockReceiptProductRequest();
        line.setProductId(product.getId());
        line.setQuantity(new BigDecimal(quantity));
        line.setCostPrice(costPrice);
        return line;
    }

    private static StockReceiptCreateRequest receipt(StockReceiptProductRequest... lines) {
        StockReceiptCreateRequest request = new StockReceiptCreateRequest();
        request.setProducts(List.of(lines));
        request.setClientRequestId(UUID.randomUUID());
        return request;
    }

    private static StockAdjustRequest adjust(ProductResponse product, String actual, String expected) {
        StockAdjustRequest request = new StockAdjustRequest();
        request.setProductId(product.getId());
        request.setActualStock(new BigDecimal(actual));
        request.setExpectedStock(new BigDecimal(expected));
        return request;
    }

    private Long getCostPrice(ProductResponse product) {
        return _jdbcTemplate.queryForObject("SELECT cost_price FROM product WHERE id = ?", Long.class,
                product.getId());
    }

    @Test
    @DisplayName("Nhập hàng: kho cộng thêm, giá nhập đổi theo phiếu, tổng phiếu đúng")
    void receivesGoods() {
        StockReceiptResponse saved = _stockReceiptService.create(_shop.staff(), _shop.id(),
                receipt(receiptLine(_tile, "30.5", 145_000), receiptLine(_shower, "2", 390_000)));

        // 30,5 x 145.000 = 4.422.500, thêm 2 x 390.000 = 780.000
        assertThat(saved.getTotalAmount()).isEqualTo(5_202_500);
        assertThat(getStock(_tile.getId())).isEqualByComparingTo("51");
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("7");
        assertThat(getCostPrice(_tile)).isEqualTo(145_000);
    }

    @Test
    @DisplayName("Bỏ chọn Cập nhật giá nhập thì kho vẫn cộng nhưng giá nhập giữ nguyên")
    void keepsCostPriceWhenAsked() {
        StockReceiptCreateRequest request = receipt(receiptLine(_shower, "1", 0));
        request.setUpdateCostPrice(false);

        _stockReceiptService.create(_shop.staff(), _shop.id(), request);

        assertThat(getStock(_shower.getId())).isEqualByComparingTo("6");
        assertThat(getCostPrice(_shower)).isEqualTo(380_000);
    }

    @Test
    @DisplayName("Bấm Lưu phiếu 5 lần cùng lúc thì kho chỉ cộng một lần")
    void savesOneReceiptWhenPressedManyTimes() throws Exception {
        StockReceiptCreateRequest request = receipt(receiptLine(_shower, "10", 380_000));
        Set<String> codes = ConcurrentHashMap.newKeySet();

        int succeeded = runTogether(5,
                () -> codes.add(_stockReceiptService.create(_shop.staff(), _shop.id(), request).getCode()));

        assertThat(succeeded).isEqualTo(5);
        assertThat(codes).hasSize(1);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("15");
    }

    @Test
    @DisplayName("Một món ghi hai dòng, hoặc món đã ngừng kinh doanh, thì không lưu phiếu")
    void rejectsWrongReceipts() {
        assertFails(HttpStatus.BAD_REQUEST, () -> _stockReceiptService.create(_shop.staff(), _shop.id(),
                receipt(receiptLine(_shower, "1", 1), receiptLine(_shower, "1", 1))));

        ProductActiveRequest inactive = new ProductActiveRequest();
        inactive.setIds(Set.of(_shower.getId()));
        inactive.setIsActive(false);
        _productService.updateActive(_shop.owner(), _shop.id(), inactive);

        assertFails(HttpStatus.CONFLICT, () -> _stockReceiptService.create(_shop.staff(), _shop.id(),
                receipt(receiptLine(_tile, "1", 1), receiptLine(_shower, "1", 1))));
        // Phiếu có một dòng sai thì dòng đúng cũng không được cộng vào kho
        assertThat(getStock(_tile.getId())).isEqualByComparingTo("20.5");
    }

    @Test
    @DisplayName("Nhân viên chỉ thấy giá nhập trên phiếu do chính mình lập")
    void hidesOthersReceiptPricesFromStaff() {
        _stockReceiptService.create(_shop.owner(), _shop.id(), receipt(receiptLine(_shower, "1", 380_000)));
        _stockReceiptService.create(_shop.staff(), _shop.id(), receipt(receiptLine(_tile, "1", 140_000)));

        List<StockReceiptResponse> receipts = _stockReceiptService
                .search(_shop.staff(), _shop.id(), new TableFilterRequest()).getItems();

        assertThat(receipts).hasSize(2);
        assertThat(receipts).filteredOn(receipt -> receipt.getAccountName().equals("Bố"))
                .allMatch(receipt -> receipt.getTotalAmount() == null
                        && receipt.getProducts().getFirst().getCostPrice() == null);
        assertThat(receipts).filteredOn(receipt -> receipt.getAccountName().equals("Nhân viên"))
                .allMatch(receipt -> receipt.getTotalAmount() == 140_000);
    }

    @Test
    @DisplayName("Kiểm kê: gõ số đếm được, máy tự tính phần chênh")
    void adjustsToCountedAmount() {
        assertThat(_stockService.adjust(_shop.owner(), _shop.id(), adjust(_shower, "3", "5")).getAmount())
                .isEqualByComparingTo("-2");
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("3");
    }

    @Test
    @DisplayName("Kiểm kê bị từ chối khi: không phải chủ, số không đổi, hoặc có người vừa bán trong lúc đếm")
    void rejectsWrongAdjustments() {
        assertFails(HttpStatus.FORBIDDEN,
                () -> _stockService.adjust(_shop.staff(), _shop.id(), adjust(_shower, "3", "5")));
        assertFails(HttpStatus.BAD_REQUEST,
                () -> _stockService.adjust(_shop.owner(), _shop.id(), adjust(_shower, "5", "5")));

        // Chủ mở màn hình lúc tồn là 5, trong lúc đi đếm thì nhân viên bán 1 cái
        _saleOrderService.create(_shop.staff(), _shop.id(), order(line(_shower, "1")));
        assertFails(HttpStatus.CONFLICT,
                () -> _stockService.adjust(_shop.owner(), _shop.id(), adjust(_shower, "5", "5")));
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("4");
    }

    @Test
    @DisplayName("6 người bán và 6 người nhập cùng một món cùng lúc: sổ kho vẫn đúng từng dòng")
    void keepsLedgerConsistentWhenSellingAndReceivingTogether() throws Exception {
        AtomicInteger turn = new AtomicInteger();

        int succeeded = runTogether(12, () -> turn.getAndIncrement() % 2 == 0
                ? _saleOrderService.create(_shop.staff(), _shop.id(), order(line(_tile, "1.25")))
                : _stockReceiptService.create(_shop.staff(), _shop.id(), receipt(receiptLine(_tile, "2", 140_000))));

        assertThat(succeeded).isEqualTo(12);
        // 20,5 - 6 x 1,25 + 6 x 2 = 25
        assertThat(getStock(_tile.getId())).isEqualByComparingTo("25");
        // Với từng dòng: tồn sau = tổng thay đổi của mọi dòng từ đầu tới dòng đó. Đếm các dòng sai, phải là 0
        assertThat(_jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT balance, SUM(amount) OVER (PARTITION BY product_id ORDER BY seq) AS total
                    FROM stock WHERE product_id = ?
                ) ledger WHERE balance <> total
                """, Integer.class, _tile.getId())).isZero();
    }

    @Test
    @DisplayName("Lọc hàng sắp hết: chỉ ra món có tồn từ ngưỡng trở xuống")
    void findsLowStock() {
        _jdbcTemplate.update("UPDATE product SET min_stock = 5 WHERE shop_id = ?", _shop.id());
        StockSearchRequest request = new StockSearchRequest();
        request.setLowStockOnly(true);

        assertThat(_stockService.search(_shop.staff(), _shop.id(), request).getItems())
                .extracting(StockResponse::getProductName).containsExactly("Vòi sen");
    }

    @Test
    @DisplayName("Sổ kho chỉ thêm: sửa hay xoá thẳng trong database đều bị PostgreSQL từ chối")
    void databaseProtectsLedger() {
        assertThatThrownBy(() -> _jdbcTemplate.update("UPDATE stock SET amount = 100 WHERE product_id = ?",
                _tile.getId())).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> _jdbcTemplate.update("DELETE FROM stock WHERE product_id = ?", _tile.getId()))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> _jdbcTemplate.execute("TRUNCATE action_history"))
                .isInstanceOf(DataAccessException.class);
    }
}
