package com.thesis.backend.controller;

import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.dto.catalog.response.ProductResponse;
import com.thesis.backend.dto.inventory.request.AdjustStockRequest;
import com.thesis.backend.dto.inventory.request.CreateReceiptRequest;
import com.thesis.backend.dto.inventory.response.MovementResponse;
import com.thesis.backend.dto.inventory.response.ReceiptResponse;
import com.thesis.backend.service.inventory.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER KHO – /api/inventory/...
 * Mô tả API cho frontend: design/frontendInstruction.md mục 4.8.
 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
// "extends BaseController": quy ước bộ khung – mọi controller dùng chung getUserHeader() / handleException().
public class InventoryController extends BaseController {

    private final InventoryService _inventoryService;

    /** POST /api/inventory/receipts – nhập hàng (tạo phiếu nhập). Trả 201. */
    @PostMapping("/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    public ReceiptResponse createReceipt(@Valid @RequestBody CreateReceiptRequest req) {
        return _inventoryService.createReceipt(req);
    }

    /** GET /api/inventory/receipts – 50 phiếu nhập gần nhất. */
    @GetMapping("/receipts")
    public List<ReceiptResponse> receipts() {
        return _inventoryService.recentReceipts();
    }

    /** POST /api/inventory/adjustments – kiểm kê. Chỉ CHỦ (SecurityConfig – D15). */
    @PostMapping("/adjustments")
    public MovementResponse adjust(@Valid @RequestBody AdjustStockRequest req) {
        return _inventoryService.adjust(req);
    }

    /** GET /api/inventory/low-stock – hàng sắp hết / hết. Chủ và nhân viên đều xem được. */
    @GetMapping("/low-stock")
    public List<ProductResponse> lowStock() {
        return _inventoryService.lowStock();
    }

    /** GET /api/inventory/movements?productId=1 – sổ kho của một sản phẩm. productId bắt buộc. */
    @GetMapping("/movements")
    public List<MovementResponse> movements(@RequestParam Long productId) {
        return _inventoryService.movements(productId);
    }
}
