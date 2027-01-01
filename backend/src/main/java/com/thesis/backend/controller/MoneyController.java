package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.money.request.MoneyAdjustRequest;
import com.thesis.backend.dto.money.request.MoneyIdsRequest;
import com.thesis.backend.dto.money.request.MoneyUpdateRequest;
import com.thesis.backend.dto.money.response.MoneyResponse;
import com.thesis.backend.service.money.MoneyService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/money")
@RequiredArgsConstructor
public class MoneyController extends BaseController {
    private final MoneyService _moneyService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<MoneyResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_moneyService.search(getUserHeader(), shopId, request));
    }

    @PostMapping("/adjust")
    public ResponseEntity<MoneyResponse> adjust(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody MoneyAdjustRequest request) {
        return ResponseEntity.ok(_moneyService.adjust(getUserHeader(), shopId, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<MoneyResponse> update(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody MoneyUpdateRequest request) {
        return ResponseEntity.ok(_moneyService.update(getUserHeader(), shopId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_moneyService.delete(getUserHeader(), shopId, id));
    }

    @PostMapping("/delete")
    public ResponseEntity<Boolean> deleteAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody MoneyIdsRequest request) {
        return ResponseEntity.ok(_moneyService.deleteAll(getUserHeader(), shopId, request));
    }
}
