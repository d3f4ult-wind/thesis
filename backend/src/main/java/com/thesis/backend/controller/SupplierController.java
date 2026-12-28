package com.thesis.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.supplier.request.SupplierActiveRequest;
import com.thesis.backend.dto.supplier.request.SupplierRequest;
import com.thesis.backend.dto.supplier.response.SupplierResponse;
import com.thesis.backend.service.supplier.SupplierService;
import com.thesis.backend.shared.controller.BaseController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Địa chỉ API của nhà phân phối. Quyền được kiểm tra trong SupplierService. */
@RestController
@RequestMapping("/supplier")
@RequiredArgsConstructor
public class SupplierController extends BaseController {
    private final SupplierService _supplierService;

    @GetMapping
    public ResponseEntity<List<SupplierResponse>> getAll(@RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_supplierService.getAll(getUserHeader(), shopId));
    }

    @PostMapping
    public ResponseEntity<SupplierResponse> create(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(_supplierService.create(getUserHeader(), shopId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupplierResponse> update(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(_supplierService.update(getUserHeader(), shopId, id, request));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<SupplierResponse> updateActive(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody SupplierActiveRequest request) {
        return ResponseEntity.ok(_supplierService.updateActive(getUserHeader(), shopId, id, request));
    }
}
