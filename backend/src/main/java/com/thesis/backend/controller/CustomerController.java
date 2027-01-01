package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.customer.request.CustomerIdsRequest;
import com.thesis.backend.dto.customer.request.CustomerRequest;
import com.thesis.backend.dto.customer.response.CustomerDetailResponse;
import com.thesis.backend.dto.customer.response.CustomerResponse;
import com.thesis.backend.service.customer.CustomerService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/customer")
@RequiredArgsConstructor
public class CustomerController extends BaseController {
    private final CustomerService _customerService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<CustomerResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_customerService.search(getUserHeader(), shopId, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerDetailResponse> get(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_customerService.get(getUserHeader(), shopId, id));
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.ok(_customerService.create(getUserHeader(), shopId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CustomerResponse> update(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.ok(_customerService.update(getUserHeader(), shopId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_customerService.delete(getUserHeader(), shopId, id));
    }

    @PostMapping("/delete")
    public ResponseEntity<Boolean> deleteAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody CustomerIdsRequest request) {
        return ResponseEntity.ok(_customerService.deleteAll(getUserHeader(), shopId, request));
    }
}
