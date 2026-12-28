package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.sale.request.SaleOrderCancelRequest;
import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderPaymentRequest;
import com.thesis.backend.dto.sale.request.SaleOrderSearchRequest;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.service.sale.SaleOrderService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Địa chỉ API của đơn hàng.
 *
 * Controller chỉ làm ba việc: nhận dữ liệu, để @Valid kiểm tra, rồi gọi service. Luật bán hàng nằm hết ở SaleOrderService.
 * Không có API sửa đơn và xoá đơn, vì đơn đã lưu là chứng từ.
 */
@RestController
@RequestMapping("/sale-order")
@RequiredArgsConstructor
public class SaleOrderController extends BaseController {
    private final SaleOrderService _saleOrderService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<SaleOrderResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderSearchRequest request) {
        return ResponseEntity.ok(_saleOrderService.search(getUserHeader(), shopId, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SaleOrderResponse> get(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_saleOrderService.get(getUserHeader(), shopId, id));
    }

    @PostMapping
    public ResponseEntity<SaleOrderResponse> create(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderCreateRequest request) {
        return ResponseEntity.ok(_saleOrderService.create(getUserHeader(), shopId, request));
    }

    @PatchMapping("/{id}/payment")
    public ResponseEntity<SaleOrderResponse> updatePayment(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderPaymentRequest request) {
        return ResponseEntity.ok(_saleOrderService.updatePayment(getUserHeader(), shopId, id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<SaleOrderResponse> cancel(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderCancelRequest request) {
        return ResponseEntity.ok(_saleOrderService.cancel(getUserHeader(), shopId, id, request));
    }
}
