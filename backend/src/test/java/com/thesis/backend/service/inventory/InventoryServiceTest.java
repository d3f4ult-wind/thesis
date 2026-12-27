package com.thesis.backend.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.thesis.backend.dto.inventory.request.AdjustStockRequest;
import com.thesis.backend.dto.inventory.request.CreateReceiptRequest;
import com.thesis.backend.dto.inventory.response.ReceiptResponse;
import com.thesis.backend.dto.order.request.CreateOrderRequest;
import com.thesis.backend.dto.order.response.OrderResponse;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.order.OrderStatus;
import com.thesis.backend.entity.order.PaymentMethod;
import com.thesis.backend.service.FakeShop;
import com.thesis.backend.shared.exception.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** UNIT TEST: nhập hàng, kiểm kê, và quy tắc "tồn kho luôn khớp sổ kho" (25/12/2026). Dữ liệu giả nằm ở FakeShop. */
class InventoryServiceTest {

    private FakeShop shop;
    private Product pipe;

    @BeforeEach
    void openShop() {
        shop = new FakeShop();
        pipe = shop.addProduct(1, "Ống PPR D25", "45000", "32000", "120");
    }

    // ------------------------------------------------------------------ nhập hàng

    @Test
    void receiptAddsStockAndUpdatesCostPrice() {
        ReceiptResponse r = receive("50", "33000", null, null);   // null = mặc định có đổi giá nhập
        assertThat(r.totalAmount()).isEqualByComparingTo("1650000");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("170");
        assertThat(pipe.getCostPrice()).isEqualByComparingTo("33000");
        shop.assertStockMatchesLedger();
        verify(shop.activityLog).record(ActivityAction.STOCK_RECEIPT, "STOCK_RECEIPT", r.id(), r.code(),
                "1 mặt hàng, tổng 1.650.000 đ");
    }

    /** Bỏ dấu tích "Cập nhật giá nhập" (ví dụ mua gấp một lô giá cao): tồn vẫn cộng, giá nhập giữ nguyên. */
    @Test
    void receiptCanKeepTheOldCostPrice() {
        receive("5", "40000", false, null);
        assertThat(pipe.getStockQty()).isEqualByComparingTo("125");
        assertThat(pipe.getCostPrice()).isEqualByComparingTo("32000");
    }

    @Test
    void cannotReceiveDiscontinuedProduct() {
        pipe.setActive(false);
        assertThatThrownBy(() -> receive("5", "32000", null, null)).hasMessageContaining("ngừng kinh doanh");
        assertThat(shop.receipts).isEmpty();
        assertThat(shop.ledger).isEmpty();
    }

    /** Bấm "Lưu phiếu" hai lần vì mất mạng: kho chỉ cộng một lần. Sửa phiếu rồi bấm lại: phải báo cho biết. */
    @Test
    void pressingSaveTwiceAddsStockOnce() {
        String form = "7c1d9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b";
        ReceiptResponse first = receive("50", "32000", null, form);
        ReceiptResponse second = receive("50", "32000", null, form);
        assertThat(second.code()).isEqualTo(first.code());
        assertThat(pipe.getStockQty()).isEqualByComparingTo("170");

        assertThatThrownBy(() -> receive("60", "32000", null, form))
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("RECEIPT_ALREADY_SAVED");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("170");
        shop.assertStockMatchesLedger();
    }

    // ------------------------------------------------------------------ kiểm kê

    @Test
    void adjustRecordsTheDifference() {
        var movement = shop.inventoryService.adjust(count("118", "120", "Hỏng 2 cây"));
        assertThat(movement.quantityChange()).isEqualByComparingTo("-2");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("118");
        shop.assertStockMatchesLedger();
        verify(shop.activityLog).record(ActivityAction.STOCK_ADJUST, "PRODUCT", 1L, "Ống PPR D25",
                "Tồn 120 → 118 cái, ghi chú: Hỏng 2 cây");
    }

    /** Màn hình ghi 120, đang đi đếm thì có người bán 2 cây: số vừa đếm không dùng được nữa, phải báo đếm lại. */
    @Test
    void adjustFromStaleScreenIsRejected() {
        sellPipes("2");
        assertThatThrownBy(() -> shop.inventoryService.adjust(count("118", "120", null)))
                .hasMessageContaining("118 cái")
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("CONCURRENT_UPDATE");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("118");
        assertThat(shop.ledger).hasSize(1);   // chỉ có dòng bán
    }

    @Test
    void adjustWithoutDifferenceIsRejected() {
        // 120.00 và 120 là cùng một số, không được coi là có chênh lệch.
        assertThatThrownBy(() -> shop.inventoryService.adjust(count("120.00", "120", null)))
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("NO_CHANGE");
        assertThat(shop.ledger).isEmpty();
    }

    // ------------------------------------------------------------------ làm nhiều việc liên tiếp

    /**
     * Bán, nhập, kiểm kê, huỷ ngẫu nhiên 500 lần rồi đối chiếu: tồn phải bằng tồn ban đầu cộng tổng sổ kho.
     * Test này để bắt những trường hợp mình không nghĩ ra được khi viết từng ca bằng tay.
     * new Random(2026): số ngẫu nhiên có "hạt giống" cố định, nên lần nào chạy cũng ra đúng dãy đó, hỏng thì lặp lại được.
     */
    @Test
    void stockAlwaysMatchesLedgerAfterManyOperations() {
        Random random = new Random(2026);
        List<OrderResponse> sold = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            // nextInt(n): số nguyên ngẫu nhiên từ 0 tới n − 1. Chia 4 để có số lẻ như 1.25, 2.5 (bán theo mét, theo m²).
            String qty = new BigDecimal(random.nextInt(40) + 1).divide(new BigDecimal(4)).toPlainString();
            switch (random.nextInt(4)) {
                case 0 -> sold.add(sellPipes(qty));
                case 1 -> receive(qty, "32000", null, null);
                case 2 -> {
                    BigDecimal now = pipe.getStockQty();
                    shop.inventoryService.adjust(count(now.abs().add(BigDecimal.ONE).toPlainString(), now.toPlainString(), null));
                }
                default -> {
                    if (!sold.isEmpty()) {
                        shop.orderService.cancel(sold.remove(random.nextInt(sold.size())).id());
                    }
                }
            }
        }
        shop.assertStockMatchesLedger();
        // Đơn nào đã huỷ thì phải ở trạng thái huỷ, đơn còn lại thì hoàn thành.
        long completed = shop.orders.values().stream().filter(o -> o.getStatus() == OrderStatus.COMPLETED).count();
        assertThat(completed).isEqualTo(sold.size());
    }

    // ------------------------------------------------------------------ hàm phụ

    private ReceiptResponse receive(String qty, String cost, Boolean updateCost, String formId) {
        return shop.inventoryService.createReceipt(new CreateReceiptRequest(null, null, updateCost,
                List.of(new CreateReceiptRequest.Item(1L, new BigDecimal(qty), new BigDecimal(cost))), formId));
    }

    /** Kiểm kê ống PPR: đếm được actual, màn hình đang hiện onScreen. */
    private static AdjustStockRequest count(String actual, String onScreen, String note) {
        return new AdjustStockRequest(1L, new BigDecimal(actual), note, new BigDecimal(onScreen));
    }

    /** Bán ống PPR, cho phép bán âm để test không dừng giữa chừng khi hết hàng. */
    private OrderResponse sellPipes(String qty) {
        return shop.orderService.create(new CreateOrderRequest(null, null, PaymentMethod.CASH, null, null, null, true,
                List.of(new CreateOrderRequest.Item(1L, new BigDecimal(qty), null)), null), FakeShop.SELLER_ID);
    }
}
