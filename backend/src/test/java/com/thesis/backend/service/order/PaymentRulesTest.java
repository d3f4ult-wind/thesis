package com.thesis.backend.service.order;

import com.thesis.backend.dto.order.request.UpdatePaymentRequest;
import com.thesis.backend.entity.activity.ActivityAction;
import com.thesis.backend.entity.order.PaymentStatus;
import com.thesis.backend.entity.order.SalesOrder;
import com.thesis.backend.entity.seller.Seller;
import com.thesis.backend.repository.order.SalesOrderRepository;
import com.thesis.backend.repository.seller.SellerRepository;
import com.thesis.backend.service.activity.ActivityLogService;
import com.thesis.backend.service.catalog.CatalogService;
import com.thesis.backend.service.inventory.StockLedger;
import com.thesis.backend.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST: quy tắc thu nợ & tra đơn sau rà soát kịch bản xấu (D22, 05/12/2026; bổ sung 25/12/2026).
 *
 * mock(X.class) = tạo đối tượng X "giả" (thư viện Mockito): không đụng tới CSDL thật, ta tự quy định nó trả về gì
 * bằng when(...).thenReturn(...). Nhờ vậy test chạy rất nhanh và chỉ kiểm tra đúng logic của OrderService.
 */
class PaymentRulesTest {

    private final SalesOrderRepository orderRepo = mock(SalesOrderRepository.class);
    private final ActivityLogService activityLog = mock(ActivityLogService.class);
    private final OrderService service = new OrderService(orderRepo, mock(CatalogService.class),
            mock(SellerRepository.class), mock(StockLedger.class), activityLog);

    /** Đơn 1.000.000 đ, khách đã trả 600.000 đ. */
    private SalesOrder order() {
        Seller seller = new Seller();
        seller.setId(1L);
        seller.setName("Mẹ");
        SalesOrder o = new SalesOrder();
        o.setId(7L);
        o.setCode("HD261205-00007");
        o.setSeller(seller);
        o.setTotalAmount(new BigDecimal("1000000"));
        o.applyPayment(new BigDecimal("600000"));
        return o;
    }

    /** Viết gọn: pay(tổng mới, số đang hiện trên màn hình, ghi chú). */
    private static UpdatePaymentRequest pay(String newTotal, String onScreen, String note) {
        return new UpdatePaymentRequest(new BigDecimal(newTotal), new BigDecimal(onScreen), note);
    }

    @Test
    void staffCannotDecreasePaidAmount() {
        when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(order()));
        assertThatThrownBy(() -> service.updatePayment(7L,
                pay("100000", "600000", null), false))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Không được giảm");
    }

    @Test
    void ownerCanCorrectPaidAmountDownward() {
        when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(order()));
        var res = service.updatePayment(7L, pay("100000", "600000", "gõ thừa số 0"), true);
        assertThat(res.paidAmount()).isEqualByComparingTo("100000");
        assertThat(res.paymentStatus()).isEqualTo(PaymentStatus.PARTIAL);
        // Ghi chú đơn phải cho biết sửa từ bao nhiêu thành bao nhiêu, vì sao.
        assertThat(res.note()).isEqualTo("Sửa số đã trả 600.000 đ thành 100.000 đ, lý do: gõ thừa số 0");
        // Nhật ký thao tác cũng phải có một dòng. verify(...): kiểm tra hàm đã được gọi đúng với các tham số này.
        verify(activityLog).record(ActivityAction.PAYMENT_REDUCE, "SALES_ORDER", 7L, "HD261205-00007",
                "Khách đã trả 600.000 đ → 100.000 đ, lý do: gõ thừa số 0");
    }

    /** Giảm tiền mà không ghi lý do -> từ chối, số đã trả giữ nguyên. */
    @Test
    void decreaseWithoutReasonIsRejected() {
        SalesOrder o = order();
        when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.updatePayment(7L, pay("100000", "600000", "   "), true))
                .hasMessageContaining("Nhập lý do");
        assertThat(o.getPaidAmount()).isEqualByComparingTo("600000");
    }

    /**
     * HAI MÁY CÙNG THU NỢ (lỗi số 1 trong design/NHAT_KY_SUA_LOI.md).
     * Đơn 1.000.000, đã trả 600.000. Bố thu 100.000 -> 700.000. Màn hình của Mẹ vẫn hiện 600.000, Mẹ thu 200.000 nên
     * gửi tổng 800.000. Trước đây 800.000 được ghi thẳng (mất 100.000 Bố vừa thu). Giờ phải bị từ chối.
     */
    @Test
    void collectingFromStaleScreenIsRejected() {
        SalesOrder o = order();
        when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(o));
        service.updatePayment(7L, pay("700000", "600000", null), true);
        assertThatThrownBy(() -> service.updatePayment(7L, pay("800000", "600000", null), true))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("700.000 đ")
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("CONCURRENT_UPDATE");
        assertThat(o.getPaidAmount()).isEqualByComparingTo("700000");   // tiền Bố thu vẫn còn nguyên
        // Mẹ tải lại đơn, thấy 700.000, thu 200.000 -> tổng đúng 900.000.
        var res = service.updatePayment(7L, pay("900000", "700000", null), true);
        assertThat(res.remainingAmount()).isEqualByComparingTo("100000");
    }

    @Test
    void staffCanCollectMore() {
        when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(order()));
        // Gõ thừa 1 đồng so với tổng đơn 1.000.000 -> từ chối, đơn chưa đổi gì.
        assertThatThrownBy(() -> service.updatePayment(7L, pay("1000001", "600000", null), false))
                .hasMessageContaining("lớn hơn tổng đơn");
        var res = service.updatePayment(7L, pay("1000000", "600000", null), false);
        assertThat(res.paymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void searchRejectsReversedOrHugeRange() {
        assertThatThrownBy(() -> service.search(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1),
                null, null, false, null)).hasMessageContaining("không được trước");
        assertThatThrownBy(() -> service.search(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 12, 1),
                null, null, false, null)).hasMessageContaining("tối đa");
        // Riêng "chỉ đơn còn nợ" thì tra được khoảng dài (nợ cũ không bị khuất).
        assertThat(service.search(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 12, 1), null, null, true, null)).isEmpty();
    }
}
