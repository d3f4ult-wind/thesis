package com.thesis.backend.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.statistic.response.*;
import com.thesis.backend.service.statistic.RevenueBookService;
import com.thesis.backend.service.statistic.StatisticExcelService;
import com.thesis.backend.service.statistic.StatisticService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.enums.EStatisticPeriod;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Địa chỉ API của thống kê và các file Excel báo cáo. Chỉ chủ cửa hàng gọi được. */
@RestController
@RequestMapping("/statistic")
@RequiredArgsConstructor
public class StatisticController extends BaseController {
    private final StatisticService _statisticService;
    private final StatisticExcelService _statisticExcelService;
    private final RevenueBookService _revenueBookService;

    @GetMapping("/revenue")
    public ResponseEntity<StatisticRevenueResponse> getRevenue(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "period", required = false) EStatisticPeriod period) {
        return ResponseEntity.ok(_statisticService.getRevenue(getUserHeader(), shopId, fromDate, toDate, period));
    }

    @PostMapping("/product/search")
    public ResponseEntity<PagedResponse<StatisticProductResponse>> searchProducts(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_statisticService.searchProducts(getUserHeader(), shopId, request));
    }

    @GetMapping("/category")
    public ResponseEntity<List<StatisticCategoryResponse>> getCategories(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(_statisticService.getCategories(getUserHeader(), shopId, fromDate, toDate));
    }

    @PostMapping("/stock-alert/search")
    public ResponseEntity<PagedResponse<StatisticStockAlertResponse>> searchStockAlerts(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_statisticService.searchStockAlerts(getUserHeader(), shopId, request));
    }

    @GetMapping("/slow-product")
    public ResponseEntity<List<StatisticSlowProductResponse>> getSlowProducts(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam(name = "days", defaultValue = "30") int days) {
        return ResponseEntity.ok(_statisticService.getSlowProducts(getUserHeader(), shopId, days));
    }

    @GetMapping("/account")
    public ResponseEntity<List<StatisticAccountResponse>> getAccounts(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(_statisticService.getAccounts(getUserHeader(), shopId, fromDate, toDate));
    }

    @GetMapping("/time")
    public ResponseEntity<StatisticTimeResponse> getTimes(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(_statisticService.getTimes(getUserHeader(), shopId, fromDate, toDate));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok()
                .contentType(ExcelController.XLSX_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("statistic.xlsx").build().toString())
                .body(_statisticExcelService.export(getUserHeader(), shopId, fromDate, toDate));
    }

    /** Sổ doanh thu mẫu S1a-HKD để kê khai thuế. */
    @GetMapping("/revenue-book")
    public ResponseEntity<byte[]> exportRevenueBook(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("from_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam("to_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok()
                .contentType(ExcelController.XLSX_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("S1a-HKD.xlsx").build().toString())
                .body(_revenueBookService.export(getUserHeader(), shopId, fromDate, toDate));
    }
}
