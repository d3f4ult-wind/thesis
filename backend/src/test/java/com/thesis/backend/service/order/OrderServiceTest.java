package com.thesis.backend.service.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.thesis.backend.dto.order.request.CreateOrderRequest;
import com.thesis.backend.dto.order.request.UpdatePaymentRequest;
import com.thesis.backend.dto.order.response.OrderResponse;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.inventory.MovementType;
import com.thesis.backend.entity.order.OrderStatus;
import com.thesis.backend.entity.order.PaymentMethod;
import com.thesis.backend.entity.order.PaymentStatus;
import com.thesis.backend.service.FakeShop;
import com.thesis.backend.shared.exception.ApiException;
import com.thesis.backend.shared.exception.InsufficientStockException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * UNIT TEST: bán hàng và huỷ đơn – phần đụng tới tiền và tồn kho nhiều nhất (25/12/2026).
 * Dữ liệu và các repository giả nằm ở FakeShop.
 */
class OrderServiceTest {

    private FakeShop shop;
    private Product pipe;    // ống PPR: 45.000 đ/cây, còn 120
    private Product tile;    // gạch 60x60: 320.000 đ/m², còn 45,5
    private Product soldOut; // vòi sen: 500.000 đ/bộ, hết hàng

    /** @BeforeEach: chạy trước MỖI hàm test, nên test nào cũng bắt đầu với một cửa hàng mới tinh. */
    @BeforeEach
    void openShop() {
        shop = new FakeShop();
        pipe = shop.addProduct(1, "Ống PPR D25", "45000", "32000", "120");
        tile = shop.addProduct(2, "Gạch 60x60", "320000", "250000", "45.5");
        soldOut = shop.addProduct(3, "Vòi sen", "500000", "350000", "0");
    }

    // ------------------------------------------------------------------ tính tiền

    /**
     * Đúng ví dụ ghi ở OrderService.create: 5 cây ống PPR + 2 m² gạch (bớt còn 300.000), giảm 20.000, khách cọc 200.000.
     * Tiền hàng 225.000 + 600.000 = 825.000 ; tổng 805.000 ; còn nợ 605.000.
     */
    @Test
    void sellsWithBargainedPriceDiscountAndDeposit() {
        OrderResponse o = sell("20000", "200000", item(1, "5", null), item(2, "2", "300000"));

        assertThat(o.subtotal()).isEqualByComparingTo("825000");
        assertThat(o.totalAmount()).isEqualByComparingTo("805000");
        assertThat(o.remainingAmount()).isEqualByComparingTo("605000");
        assertThat(o.paymentStatus()).isEqualTo(PaymentStatus.PARTIAL);
        // Giá niêm yết vẫn được giữ lại bên cạnh giá đã bớt.
        assertThat(o.items().get(1).listPrice()).isEqualByComparingTo("320000");
        assertThat(o.items().get(1).unitPrice()).isEqualByComparingTo("300000");
        // Kho: trừ đúng số, mỗi món một dòng sổ kho.
        assertThat(pipe.getStockQty()).isEqualByComparingTo("115");
        assertThat(tile.getStockQty()).isEqualByComparingTo("43.5");
        assertThat(shop.ledger).hasSize(2).allMatch(m -> m.getMovementType() == MovementType.SALE);
        shop.assertStockMatchesLedger();
    }

    /** Bán lẻ 2,5 m² giá 280.001 đ = 700.002,5 đ -> làm tròn 700.003 đ. */
    @Test
    void roundsHalfDongUp() {
        OrderResponse o = sell(null, null, item(2, "2.5", "280001"));
        assertThat(o.totalAmount()).isEqualByComparingTo("700003");
        assertThat(o.paymentStatus()).isEqualTo(PaymentStatus.PAID);   // không gửi số đã trả = khách trả đủ
    }

    @Test
    void rejectsImpossibleMoney() {
        assertThatThrownBy(() -> sell("45001", null, item(1, "1", null))).hasMessageContaining("Giảm giá");
        assertThatThrownBy(() -> sell(null, "45001", item(1, "1", null))).hasMessageContaining("lớn hơn tổng đơn");
        assertNothingWasSaved();
    }

    // ------------------------------------------------------------------ tồn kho

    /** Cùng một mặt hàng nằm ở hai dòng (hai giá khác nhau): 30 + 20 = 50 > 45,5 nên phải báo thiếu. */
    @Test
    void addsUpTheSameProductOnTwoLines() {
        assertThatThrownBy(() -> sell(null, null, item(2, "30", null), item(2, "20", "300000")))
                .isInstanceOf(InsufficientStockException.class);
        assertNothingWasSaved();
    }

    /** Thiếu MỘT món thì cả đơn không lưu, món còn đủ hàng cũng không bị trừ. */
    @Test
    void oneMissingProductStopsTheWholeOrder() {
        assertThatThrownBy(() -> sell(null, null, item(1, "5", null), item(3, "1", null)))
                .isInstanceOf(InsufficientStockException.class);
        assertNothingWasSaved();
    }

    /** Máy báo hết nhưng ngoài kho vẫn còn: người bán bấm "Vẫn bán" thì tồn thành số âm, chờ kiểm kê sửa lại. */
    @Test
    void sellAnywayMakesStockNegative() {
        shop.orderService.create(new CreateOrderRequest(null, null, PaymentMethod.CASH, null, null, null,
                true, List.of(item(3, "2", null)), null), FakeShop.SELLER_ID);
        assertThat(soldOut.getStockQty()).isEqualByComparingTo("-2");
        shop.assertStockMatchesLedger();
    }

    @Test
    void cannotSellDiscontinuedProduct() {
        pipe.setActive(false);
        assertThatThrownBy(() -> sell(null, null, item(1, "1", null))).hasMessageContaining("Ống PPR D25");
        assertNothingWasSaved();
    }

    // ------------------------------------------------------------------ bấm lưu hai lần (lỗi số 2 trong nhật ký)

    private static final String CART = "3f2a9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b";

    /** Mạng đứt sau khi máy chủ đã lưu, người bán bấm lại: vẫn là một đơn, kho chỉ trừ một lần. */
    @Test
    void pressingSaveTwiceCreatesOneOrder() {
        OrderResponse first = sellCart(CART, "5");
        OrderResponse second = sellCart(CART, "5");

        assertThat(second.code()).isEqualTo(first.code());
        assertThat(shop.orders).hasSize(1);
        assertThat(pipe.getStockQty()).isEqualByComparingTo("115");
        shop.assertStockMatchesLedger();
    }

    /** Lưu xong nhưng tưởng chưa lưu, sửa 5 thành 6 rồi bấm lại: phải báo cho biết, không được im lặng bỏ qua phần vừa sửa. */
    @Test
    void editedCartAfterFirstSaveIsReported() {
        sellCart(CART, "5");
        assertThatThrownBy(() -> sellCart(CART, "6"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("CHƯA được lưu")
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("ORDER_ALREADY_SAVED");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("115");
    }

    /** Hai giỏ khác nhau, nội dung giống hệt nhau, vẫn là hai đơn (hai khách mua cùng một thứ là chuyện bình thường). */
    @Test
    void twoCartsWithSameContentAreTwoOrders() {
        sellCart(CART, "5");
        sellCart("aaaaaaaa-7b1d-4c55-9a0e-1c2d3e4f5a6b", "5");
        assertThat(shop.orders).hasSize(2);
        assertThat(pipe.getStockQty()).isEqualByComparingTo("110");
    }

    // ------------------------------------------------------------------ huỷ đơn

    /** Huỷ thì trả hàng về kho đúng một lần; bấm huỷ lần nữa phải báo lỗi. */
    @Test
    void cancelReturnsStockExactlyOnce() {
        OrderResponse o = sell(null, null, item(1, "3", null), item(2, "1.5", null));

        OrderResponse cancelled = shop.orderService.cancel(o.id());
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(pipe.getStockQty()).isEqualByComparingTo("120");
        assertThat(tile.getStockQty()).isEqualByComparingTo("45.5");

        assertThatThrownBy(() -> shop.orderService.cancel(o.id())).hasMessageContaining("đã huỷ");
        assertThat(shop.ledger).hasSize(4);   // 2 dòng bán + 2 dòng huỷ, lần huỷ thứ hai không thêm dòng nào
        shop.assertStockMatchesLedger();
        // Nhật ký ghi một lần. 3 × 45.000 + 1,5 × 320.000 = 615.000.
        verify(shop.activityLog, times(1)).record(ActivityAction.ORDER_CANCEL, "SALES_ORDER", o.id(), o.code(),
                "Tổng đơn 615.000 đ, khách đã trả 615.000 đ");
    }

    @Test
    void cannotCollectMoneyOnCancelledOrder() {
        OrderResponse o = sell(null, "0", item(1, "1", null));
        shop.orderService.cancel(o.id());
        assertThatThrownBy(() -> shop.orderService.updatePayment(o.id(),
                new UpdatePaymentRequest(new BigDecimal("45000"), BigDecimal.ZERO, null), true)).hasMessageContaining("đã huỷ");
    }

    /** Tài khoản quản trị không gắn với người bán nào thì không bán được. */
    @Test
    void accountWithoutSellerCannotSell() {
        assertThatThrownBy(() -> shop.orderService.create(request(null, null, null, item(1, "1", null)), null))
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("NO_SELLER");
        assertNothingWasSaved();
    }

    // ------------------------------------------------------------------ hàm phụ cho test ngắn gọn

    private static CreateOrderRequest.Item item(long productId, String qty, String unitPrice) {
        return new CreateOrderRequest.Item(productId, new BigDecimal(qty), money(unitPrice));
    }

    // "CreateOrderRequest.Item... items": nhận bao nhiêu món cũng được, Java tự gom thành mảng.
    private static CreateOrderRequest request(String discount, String paid, String cartId, CreateOrderRequest.Item... items) {
        return new CreateOrderRequest("Anh Nam", null, PaymentMethod.CASH, money(discount), money(paid), null,
                false, List.of(items), cartId);
    }

    private OrderResponse sell(String discount, String paid, CreateOrderRequest.Item... items) {
        return shop.orderService.create(request(discount, paid, null, items), FakeShop.SELLER_ID);
    }

    private OrderResponse sellCart(String cartId, String pipeQty) {
        return shop.orderService.create(request(null, null, cartId, item(1, pipeQty, null)), FakeShop.SELLER_ID);
    }

    private static BigDecimal money(String s) {
        return s == null ? null : new BigDecimal(s);
    }

    /** Đơn bị từ chối thì không được để lại dấu vết nào: không đơn, không dòng sổ kho, tồn nguyên như cũ. */
    private void assertNothingWasSaved() {
        assertThat(shop.orders).isEmpty();
        assertThat(shop.ledger).isEmpty();
        assertThat(pipe.getStockQty()).isEqualByComparingTo("120");
    }
}
