package com.thesis.backend.service.sale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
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
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.sale.request.SaleOrderCancelRequest;
import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderPaymentRequest;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.shared.enums.EPaymentStatus;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.support.DatabaseTest;

/** Bán hàng, thu nợ, huỷ đơn. Đây là phần động tới tiền nên thử kỹ nhất, kể cả khi nhiều người bấm cùng lúc. */
class SaleOrderServiceTest extends DatabaseTest {
    @Autowired
    private SaleOrderService _saleOrderService;

    private TestShop _shop;
    private ProductResponse _tile;
    private ProductResponse _shower;

    /** @BeforeEach = chạy lại trước MỖI test: mỗi test có quán mới, 20,5 m² gạch và 5 vòi sen. */
    @BeforeEach
    void setUp() {
        _shop = createShop();
        _tile = createProduct(_shop, "Gạch lát nền", 180_000, 140_000, "20.5");
        _shower = createProduct(_shop, "Vòi sen", 500_000, 380_000, "5");
    }

    private SaleOrderResponse sell(SaleOrderCreateRequest request) {
        return _saleOrderService.create(_shop.staff(), _shop.id(), request);
    }

    private static SaleOrderPaymentRequest payment(long paid, long expected, String reason) {
        SaleOrderPaymentRequest request = new SaleOrderPaymentRequest();
        request.setPaidAmount(paid);
        request.setExpectedPaidAmount(expected);
        request.setReason(reason);
        return request;
    }

    @Test
    @DisplayName("Tổng đơn = tổng các dòng - giảm giá, và kho trừ đúng số lượng lẻ")
    void sellsWithDecimalQuantity() {
        SaleOrderCreateRequest request = order(line(_tile, "2.55"), line(_shower, "1", 480_000));
        request.setDiscount(39_000L);
        request.setPaidAmount(500_000L);

        SaleOrderResponse order = sell(request);

        // 2,55 x 180.000 = 459.000, thêm vòi sen mặc cả còn 480.000, bớt 39.000 -> 900.000
        assertThat(order.getGoodsTotal()).isEqualTo(939_000);
        assertThat(order.getTotalAmount()).isEqualTo(900_000);
        assertThat(order.getPaymentStatus()).isEqualTo(EPaymentStatus.PARTIAL);
        assertThat(order.getStatus()).isEqualTo(ESaleOrderStatus.COMPLETED);
        assertThat(getStock(_tile.getId())).isEqualByComparingTo("17.95");
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("4");
    }

    @Test
    @DisplayName("Đơn giữ tên và giá lúc bán, dù sau đó sản phẩm đổi giá")
    void keepsPricesAtTheTimeOfSale() {
        SaleOrderResponse order = sell(order(line(_shower, "1")));
        _jdbcTemplate.update("UPDATE product SET name = 'Tên mới', sale_price = 999000 WHERE id = ?", _shower.getId());

        SaleOrderResponse saved = _saleOrderService.get(_shop.staff(), _shop.id(), order.getId());

        assertThat(saved.getProducts().getFirst().getProductName()).isEqualTo("Vòi sen");
        assertThat(saved.getProducts().getFirst().getProductSalePrice()).isEqualTo(500_000);
    }

    @Test
    @DisplayName("Giảm giá âm, giảm quá tổng, trả quá tổng đều bị từ chối")
    void rejectsImpossibleMoney() {
        SaleOrderCreateRequest tooMuchDiscount = order(line(_shower, "1"));
        tooMuchDiscount.setDiscount(500_001L);
        assertFails(HttpStatus.BAD_REQUEST, () -> sell(tooMuchDiscount));

        SaleOrderCreateRequest negativeDiscount = order(line(_shower, "1"));
        negativeDiscount.setDiscount(-1L);
        assertFails(HttpStatus.BAD_REQUEST, () -> sell(negativeDiscount));

        SaleOrderCreateRequest paidTooMuch = order(line(_shower, "1"));
        paidTooMuch.setPaidAmount(500_001L);
        assertFails(HttpStatus.BAD_REQUEST, () -> sell(paidTooMuch));

        // Bị từ chối thì kho không được suy suyển
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("5");
    }

    @Test
    @DisplayName("Thiếu hàng thì hỏi lại, bấm Vẫn bán thì tồn được âm")
    void asksBeforeSellingMoreThanStock() {
        SaleOrderCreateRequest request = order(line(_shower, "7"));

        assertThatThrownBy(() -> sell(request)).isInstanceOfSatisfying(ResponseStatusException.class, e -> {
            assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(e.getBody().getProperties()).containsKey("shortages");
        });

        request.setAllowNegativeStock(true);
        sell(request);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("-2");
    }

    @Test
    @DisplayName("Bấm Xác nhận 6 lần cùng lúc cho một giỏ hàng chỉ ra MỘT đơn")
    void savesOneOrderWhenPressedManyTimes() throws Exception {
        SaleOrderCreateRequest request = order(line(_shower, "1"));
        Set<UUID> ids = ConcurrentHashMap.newKeySet();

        int succeeded = runTogether(6, () -> ids.add(sell(request).getId()));

        assertThat(succeeded).isEqualTo(6);
        assertThat(ids).hasSize(1);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("4");
    }

    @Test
    @DisplayName("Cùng một giỏ mà nội dung khác thì báo lỗi kèm mã đơn đã lưu, không lẳng lặng trả đơn cũ")
    void rejectsSameRequestWithDifferentContent() {
        SaleOrderCreateRequest request = order(line(_shower, "1"));
        SaleOrderResponse saved = sell(request);

        request.setPaidAmount(100_000L);

        assertThatThrownBy(() -> sell(request)).isInstanceOfSatisfying(ResponseStatusException.class, e -> {
            assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(e.getBody().getProperties()).containsEntry("saved_order_code", saved.getCode());
        });
    }

    @Test
    @DisplayName("8 người cùng mua món còn 5 cái: đúng 5 người mua được, tồn về 0")
    void neverSellsTheSameItemTwice() throws Exception {
        int succeeded = runTogether(8, () -> sell(order(line(_shower, "1"))));

        assertThat(succeeded).isEqualTo(5);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("0");
        assertThat(_jdbcTemplate.queryForObject("SELECT COUNT(DISTINCT code) FROM sale_order WHERE shop_id = ?",
                Integer.class, _shop.id())).isEqualTo(5);
    }

    @Test
    @DisplayName("Hai đơn cùng lúc có cùng hai món nhưng viết ngược thứ tự thì không khoá chết nhau")
    void doesNotDeadlock() throws Exception {
        // AtomicInteger: bộ đếm mà nhiều luồng cùng tăng vẫn đúng. Lượt chẵn viết gạch trước, lượt lẻ viết vòi sen trước
        AtomicInteger turn = new AtomicInteger();

        int succeeded = runTogether(8, () -> sell(turn.getAndIncrement() % 2 == 0
                ? order(line(_tile, "0.5"), line(_shower, "0.5"))
                : order(line(_shower, "0.5"), line(_tile, "0.5"))));

        assertThat(succeeded).isEqualTo(8);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("1");
    }

    @Test
    @DisplayName("Thu nợ từng phần tới khi đủ")
    void collectsDebt() {
        SaleOrderResponse order = sell(order(line(_shower, "1")));
        assertThat(order.getPaymentStatus()).isEqualTo(EPaymentStatus.UNPAID);

        SaleOrderResponse partial = _saleOrderService.updatePayment(_shop.staff(), _shop.id(), order.getId(),
                payment(200_000, 0, null));
        assertThat(partial.getPaymentStatus()).isEqualTo(EPaymentStatus.PARTIAL);

        SaleOrderResponse paid = _saleOrderService.updatePayment(_shop.staff(), _shop.id(), order.getId(),
                payment(500_000, 200_000, null));
        assertThat(paid.getPaymentStatus()).isEqualTo(EPaymentStatus.PAID);
    }

    @Test
    @DisplayName("5 người cùng thu nợ một đơn: chỉ một người được, tiền không bị ghi đè")
    void collectsDebtOnce() throws Exception {
        SaleOrderResponse order = sell(order(line(_shower, "1")));

        int succeeded = runTogether(5, () -> _saleOrderService.updatePayment(_shop.staff(), _shop.id(), order.getId(),
                payment(100_000, 0, null)));

        assertThat(succeeded).isEqualTo(1);
    }

    @Test
    @DisplayName("Giảm số tiền đã trả: nhân viên không được, chủ được nhưng phải ghi lý do")
    void onlyOwnerDecreasesPaidAmount() {
        SaleOrderCreateRequest request = order(line(_shower, "1"));
        request.setPaidAmount(500_000L);
        UUID id = sell(request).getId();

        assertFails(HttpStatus.FORBIDDEN, () -> _saleOrderService.updatePayment(_shop.staff(), _shop.id(), id,
                payment(50_000, 500_000, "gõ thừa số 0")));
        assertFails(HttpStatus.BAD_REQUEST, () -> _saleOrderService.updatePayment(_shop.owner(), _shop.id(), id,
                payment(50_000, 500_000, "  ")));

        assertThat(_saleOrderService.updatePayment(_shop.owner(), _shop.id(), id,
                payment(50_000, 500_000, "gõ thừa số 0")).getPaidAmount()).isEqualTo(50_000);
        // Tiền bị sửa giảm phải để lại dấu trong nhật ký
        assertThat(_jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM action_history WHERE reference_id = ? AND detail LIKE '%gõ thừa số 0%'",
                Integer.class, id)).isEqualTo(1);
    }

    @Test
    @DisplayName("Huỷ đơn: chỉ chủ được, hàng về kho đúng một lần dù bấm nhiều lần")
    void cancelsOnce() throws Exception {
        UUID id = sell(order(line(_tile, "2.55"), line(_shower, "2"))).getId();

        assertFails(HttpStatus.FORBIDDEN, () -> _saleOrderService.cancel(_shop.staff(), _shop.id(), id,
                new SaleOrderCancelRequest()));

        int succeeded = runTogether(5, () -> _saleOrderService.cancel(_shop.owner(), _shop.id(), id,
                new SaleOrderCancelRequest()));

        assertThat(succeeded).isEqualTo(1);
        assertThat(getStock(_tile.getId())).isEqualByComparingTo("20.5");
        assertThat(getStock(_shower.getId())).isEqualByComparingTo("5");
        assertFails(HttpStatus.CONFLICT, () -> _saleOrderService.updatePayment(_shop.staff(), _shop.id(), id,
                payment(1_000, 0, null)));
    }

    @Test
    @DisplayName("Nhân viên xem đơn thì không thấy giá nhập, chủ thì thấy")
    void hidesCostPriceFromStaff() {
        UUID id = sell(order(line(_shower, "1"))).getId();

        assertThat(_saleOrderService.get(_shop.staff(), _shop.id(), id).getProducts().getFirst()
                .getProductCostPrice()).isNull();
        assertThat(_saleOrderService.get(_shop.owner(), _shop.id(), id).getProducts().getFirst()
                .getProductCostPrice()).isEqualTo(380_000);
    }

    @Test
    @DisplayName("Người quán khác không xem, không thu nợ, không huỷ được đơn của quán này")
    void isolatesShops() {
        UUID id = sell(order(line(_shower, "1"))).getId();
        TestShop other = createShop();

        assertFails(HttpStatus.FORBIDDEN, () -> _saleOrderService.get(other.owner(), _shop.id(), id));
        assertFails(HttpStatus.NOT_FOUND, () -> _saleOrderService.get(other.owner(), other.id(), id));
        assertFails(HttpStatus.NOT_FOUND, () -> _saleOrderService.cancel(other.owner(), other.id(), id,
                new SaleOrderCancelRequest()));
    }

    @Test
    @DisplayName("Sửa thẳng trong database cho tiền trả lớn hơn tổng đơn thì PostgreSQL cũng từ chối")
    void databaseRejectsWrongMoney() {
        UUID id = sell(order(line(_shower, "1"))).getId();

        assertThatThrownBy(() -> _jdbcTemplate.update("UPDATE sale_order SET paid_amount = 500001 WHERE id = ?", id))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> _jdbcTemplate.update("UPDATE sale_order SET discount = -1 WHERE id = ?", id))
                .isInstanceOf(DataAccessException.class);
        assertThat(getStock(_shower.getId())).isEqualByComparingTo(new BigDecimal("4"));
    }
}
