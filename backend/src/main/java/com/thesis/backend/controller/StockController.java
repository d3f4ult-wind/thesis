package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.stock.request.StockCreateRequest;
import com.thesis.backend.dto.stock.request.StockDeleteRequest;
import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.service.stock.StockService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/stock")
@RequiredArgsConstructor
public class StockController extends BaseController {
    private final StockService _stockService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<StockResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_stockService.search(getUserHeader(), shopId, request));
    }

    @PostMapping("/history/search")
    public ResponseEntity<PagedResponse<StockHistoryResponse>> searchHistory(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_stockService.searchHistory(getUserHeader(), shopId, request));
    }

    @PostMapping("/import")
    public ResponseEntity<StockHistoryResponse> importStock(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockCreateRequest request) {
        return ResponseEntity.ok(_stockService.importStock(getUserHeader(), shopId, request));
    }

    @PostMapping("/export")
    public ResponseEntity<StockHistoryResponse> exportStock(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockCreateRequest request) {
        return ResponseEntity.ok(_stockService.exportStock(getUserHeader(), shopId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_stockService.delete(getUserHeader(), shopId, id));
    }

    @PostMapping("/delete")
    public ResponseEntity<Boolean> deleteAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockDeleteRequest request) {
        return ResponseEntity.ok(_stockService.deleteAll(getUserHeader(), shopId, request));
    }
}
