package com.thesis.backend.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.thesis.backend.dto.history.request.ActionHistoryDeleteRequest;
import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.dto.shop.request.ShopUpdateRequest;
import com.thesis.backend.dto.shop.response.ShopResponse;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/shop")
@RequiredArgsConstructor
public class ShopController extends BaseController {
    private final ShopService _shopService;
    private final ActionHistoryService _actionHistoryService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<ShopResponse>> search(@Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_shopService.search(getUserHeader(), request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ShopResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody ShopUpdateRequest request) {
        return ResponseEntity.ok(_shopService.update(getUserHeader(), id, request));
    }

    @PostMapping("/{id}/history/search")
    public ResponseEntity<PagedResponse<ActionHistoryResponse>> searchHistory(
            @PathVariable UUID id,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_actionHistoryService.search(getUserHeader(), id, request));
    }

    @PostMapping("/{id}/history/delete")
    public ResponseEntity<Boolean> deleteHistory(
            @PathVariable UUID id,
            @Valid @RequestBody ActionHistoryDeleteRequest request) {
        return ResponseEntity.ok(_actionHistoryService.deleteAll(getUserHeader(), id, request));
    }
}
