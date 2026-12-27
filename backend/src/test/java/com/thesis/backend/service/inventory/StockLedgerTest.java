package com.thesis.backend.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.thesis.backend.entity.catalog.Product;
import com.thesis.backend.entity.inventory.MovementType;
import com.thesis.backend.entity.inventory.StockMovement;
import com.thesis.backend.repository.inventory.StockMovementRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** UNIT TEST: sổ kho – đổi tồn và ghi sổ luôn đi cùng nhau (25/12/2026). */
class StockLedgerTest {

    private final StockMovementRepository repo = mock(StockMovementRepository.class);
    private final StockLedger ledger = new StockLedger(repo);
    private final Product pipe = new Product();

    @BeforeEach
    void setUp() {
        pipe.setName("Ống PPR D25");
        pipe.setStockQty(new BigDecimal("120"));
        // save(x) trả lại chính x, giống repository thật.
        when(repo.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    /** Ví dụ ở StockLedger.record: bán 5 cây trong đơn id 15 -> tồn 120 thành 115, sổ kho thêm dòng "SALE −5, tồn sau 115". */
    @Test
    void changesStockAndWritesOneRow() {
        StockMovement m = ledger.record(pipe, MovementType.SALE, new BigDecimal("-5"), "SALES_ORDER", 15L, "HD261129-00015");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("115");
        assertThat(m.getStockAfter()).isEqualByComparingTo("115");
        assertThat(m.getQuantityChange()).isEqualByComparingTo("-5");
        assertThat(m.getRefId()).isEqualTo(15L);
    }

    /** Gõ nhầm số cực lớn: từ chối, tồn giữ nguyên và không ghi dòng nào vào sổ. */
    @Test
    void refusesAbsurdStock() {
        assertThatThrownBy(() -> ledger.record(pipe, MovementType.RECEIPT, new BigDecimal("999999999"), null, null, null))
                .hasMessageContaining("vượt giới hạn");
        assertThat(pipe.getStockQty()).isEqualByComparingTo("120");
        verify(repo, never()).save(any());
    }
}
