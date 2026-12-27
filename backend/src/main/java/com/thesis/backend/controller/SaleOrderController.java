package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderIdsRequest;
import com.thesis.backend.dto.sale.request.SaleOrderSearchRequest;
import com.thesis.backend.dto.sale.request.SaleOrderUpdateRequest;
import com.thesis.backend.dto.sale.response.SaleOrderResponse;
import com.thesis.backend.service.sale.SaleOrderService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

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

    @PatchMapping("/{id}")
    public ResponseEntity<SaleOrderResponse> update(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderUpdateRequest request) {
        return ResponseEntity.ok(_saleOrderService.update(getUserHeader(), shopId, id, request));
    }

    @PostMapping("/confirm")
    public ResponseEntity<Boolean> confirmAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderIdsRequest request) {
        return ResponseEntity.ok(_saleOrderService.confirmAll(getUserHeader(), shopId, request));
    }

    @PostMapping("/cancel")
    public ResponseEntity<Boolean> cancelAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderIdsRequest request) {
        return ResponseEntity.ok(_saleOrderService.cancelAll(getUserHeader(), shopId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_saleOrderService.delete(getUserHeader(), shopId, id));
    }

    @PostMapping("/delete")
    public ResponseEntity<Boolean> deleteAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SaleOrderIdsRequest request) {
        return ResponseEntity.ok(_saleOrderService.deleteAll(getUserHeader(), shopId, request));
    }
}
