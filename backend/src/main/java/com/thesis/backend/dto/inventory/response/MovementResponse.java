package com.thesis.backend.dto.inventory.response;

import com.thesis.backend.entity.inventory.MovementType;
import com.thesis.backend.entity.inventory.StockMovement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// Tách từ InventoryDtos của dự án gốc (REFACTOR.md R02).
/** Một dòng sổ kho trả về. */
public record MovementResponse(Long id, MovementType type, BigDecimal quantityChange,
                               BigDecimal stockAfter, String refType, Long refId,
                               String note, LocalDateTime createdAt) {
    public static MovementResponse from(StockMovement m) {
        return new MovementResponse(m.getId(), m.getMovementType(), m.getQuantityChange(),
                m.getStockAfter(), m.getRefType(), m.getRefId(), m.getNote(), m.getCreatedAt());
    }
}
