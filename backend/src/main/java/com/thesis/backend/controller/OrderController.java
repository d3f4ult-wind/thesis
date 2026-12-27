package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.order.request.CreateOrderRequest;
import com.thesis.backend.dto.order.request.UpdatePaymentRequest;
import com.thesis.backend.dto.order.response.OrderResponse;
import com.thesis.backend.dto.order.response.OrderSummary;
import com.thesis.backend.entity.account.Role;
import com.thesis.backend.entity.order.PaymentStatus;
import com.thesis.backend.service.order.OrderService;
import com.thesis.backend.shared.controller.UserHeader;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER ĐƠN HÀNG – /api/orders. Chỉ nhận yêu cầu và gọi OrderService.
 * Mô tả API cho frontend: design/frontendInstruction.md mục 4.7.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class OrderController extends BaseController {

    private final OrderService _orderService;

    /**
     * POST /api/orders – XÁC NHẬN ĐƠN (lưu đơn + trừ kho). Trả 201.
     * Thiếu hàng -> 409 INSUFFICIENT_STOCK (frontend hỏi "vẫn bán?").
     *
     * Người bán = người đang đăng nhập (D15) – lấy từ phiên, không tin giá trị frontend gửi lên.
     *
     * @param me người đang đăng nhập (@AuthenticationPrincipal: Spring Security tự truyền vào)
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest req,
                                @AuthenticationPrincipal UserHeader me) {
        return _orderService.create(req, me.getSellerId());
    }

    /**
     * GET /api/orders?from=2026-11-01&to=2026-11-30&sellerId=1&paymentStatus=PARTIAL&unpaidOnly=true&productId=4
     * – lịch sử đơn. Mọi tham số đều không bắt buộc; mặc định là các đơn hôm nay.
     *
     * @param from @DateTimeFormat(iso = DATE): đọc ngày dạng "YYYY-MM-DD" từ URL
     * @param unpaidOnly defaultValue = "false": không gửi thì = false
     * @param productId  chỉ lấy đơn có bán sản phẩm này (F18 – tra đơn theo sản phẩm)
     */
    @GetMapping
    public List<OrderSummary> search(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long sellerId,
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @RequestParam(defaultValue = "false") boolean unpaidOnly,
            @RequestParam(required = false) Long productId) {
        return _orderService.search(from, to, sellerId, paymentStatus, unpaidOnly, productId);
    }

    /** GET /api/orders/{id} – chi tiết đơn. */
    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return _orderService.get(id);
    }

    /**
     * PATCH /api/orders/{id}/payment – thu nợ. PATCH = sửa MỘT PHẦN (chỉ phần thanh toán).
     * Lưu ý: paidAmount là TỔNG đã trả; expectedPaidAmount là số đã trả màn hình đang hiện (để phát hiện máy khác vừa thu).
     * Chỉ CHỦ cửa hàng được GIẢM số đã trả (sửa khi ghi nhầm) và phải ghi lý do vào note.
     */
    @PatchMapping("/{id}/payment")
    public OrderResponse updatePayment(@PathVariable Long id, @Valid @RequestBody UpdatePaymentRequest req,
                                       @AuthenticationPrincipal UserHeader me) {
        return _orderService.updatePayment(id, req, me != null && me.role() == Role.OWNER);
    }

    /** POST /api/orders/{id}/cancel – huỷ đơn đã hoàn thành, hoàn kho. Chỉ CHỦ (SecurityConfig – D15). */
    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        return _orderService.cancel(id);
    }
}
