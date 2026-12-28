package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.stock.request.StockAdjustRequest;
import com.thesis.backend.dto.stock.request.StockReceiptCreateRequest;
import com.thesis.backend.dto.stock.request.StockSearchRequest;
import com.thesis.backend.dto.stock.response.StockHistoryResponse;
import com.thesis.backend.dto.stock.response.StockReceiptResponse;
import com.thesis.backend.dto.stock.response.StockResponse;
import com.thesis.backend.service.stock.StockReceiptService;
import com.thesis.backend.service.stock.StockService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Địa chỉ API của kho: tồn kho, sổ kho, kiểm kê, nhập hàng.
 * Không có API sửa hay xoá dòng sổ kho và phiếu nhập.
 */
@RestController
@RequestMapping("/stock")
@RequiredArgsConstructor
public class StockController extends BaseController {
    private final StockService _stockService;
    private final StockReceiptService _stockReceiptService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<StockResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockSearchRequest request) {
        return ResponseEntity.ok(_stockService.search(getUserHeader(), shopId, request));
    }

    @PostMapping("/history/search")
    public ResponseEntity<PagedResponse<StockHistoryResponse>> searchHistory(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_stockService.searchHistory(getUserHeader(), shopId, request));
    }

    @PostMapping("/adjust")
    public ResponseEntity<StockHistoryResponse> adjust(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockAdjustRequest request) {
        return ResponseEntity.ok(_stockService.adjust(getUserHeader(), shopId, request));
    }

    @PostMapping("/receipt/search")
    public ResponseEntity<PagedResponse<StockReceiptResponse>> searchReceipts(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_stockReceiptService.search(getUserHeader(), shopId, request));
    }

    @PostMapping("/receipt")
    public ResponseEntity<StockReceiptResponse> createReceipt(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody StockReceiptCreateRequest request) {
        return ResponseEntity.ok(_stockReceiptService.create(getUserHeader(), shopId, request));
    }
}
