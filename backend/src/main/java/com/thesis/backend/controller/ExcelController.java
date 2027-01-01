package com.thesis.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.thesis.backend.dto.excel.request.ExcelImportRequest;
import com.thesis.backend.dto.excel.response.ExcelImportResponse;
import com.thesis.backend.service.ai.ProductAiService;
import com.thesis.backend.service.excel.ExcelImportService;
import com.thesis.backend.service.product.ProductExcelService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.enums.EExcelImport;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/excel")
@RequiredArgsConstructor
public class ExcelController extends BaseController {
    public static final MediaType XLSX_TYPE = MediaType
            .parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ExcelImportService _excelImportService;
    private final ProductAiService _productAiService;
    private final ProductExcelService _productExcelService;

    @GetMapping("/template")
    public ResponseEntity<byte[]> getTemplate(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("type") EExcelImport type) {
        return ResponseEntity.ok()
                .contentType(XLSX_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("template.xlsx").build().toString())
                .body(_excelImportService.getTemplate(getUserHeader(), shopId, type));
    }

    @PostMapping("/product/export")
    public ResponseEntity<byte[]> exportProducts(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok()
                .contentType(XLSX_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("products.xlsx").build().toString())
                .body(_productExcelService.export(getUserHeader(), shopId, request));
    }

    @PostMapping(value = "/read", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExcelImportResponse> read(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("type") EExcelImport type,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(_excelImportService.read(getUserHeader(), shopId, type, file));
    }

    @PostMapping(value = "/read-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExcelImportResponse> readImages(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("files") List<MultipartFile> files) {
        return ResponseEntity.ok(_productAiService.readImages(getUserHeader(), shopId, files));
    }

    @PostMapping("/check")
    public ResponseEntity<ExcelImportResponse> check(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("type") EExcelImport type,
            @Valid @RequestBody ExcelImportRequest request) {
        return ResponseEntity.ok(_excelImportService.check(getUserHeader(), shopId, type, request));
    }

    @PostMapping("/import")
    public ResponseEntity<ExcelImportResponse> importRows(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("type") EExcelImport type,
            @Valid @RequestBody ExcelImportRequest request) {
        return ResponseEntity.ok(type == EExcelImport.PRODUCT
                ? _excelImportService.importProducts(getUserHeader(), shopId, request)
                : _excelImportService.importStocks(getUserHeader(), shopId, type, request));
    }
}
