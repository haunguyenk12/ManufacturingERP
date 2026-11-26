package com.erp.manufacturing.module.inventory.service;

import com.erp.manufacturing.module.inventory.domain.Item;
import com.erp.manufacturing.module.inventory.domain.MovementDirection;
import com.erp.manufacturing.module.inventory.domain.MovementType;
import com.erp.manufacturing.module.inventory.domain.StockMovement;
import com.erp.manufacturing.module.inventory.repository.StockBalanceRepository;
import com.erp.manufacturing.module.organization.domain.Warehouse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** FX-1126. The database side (real lock, real sum) is in {@code MovementOnHandSnapshotIT}. */
@DisplayName("OnHandSnapshotService")
class OnHandSnapshotServiceTest {

    private final StockBalanceRepository balanceRepository = mock(StockBalanceRepository.class);
    private final OnHandSnapshotService service = new OnHandSnapshotService(balanceRepository);

    private final Item item = Item.builder().itemId(UUID.randomUUID()).build();
    private final Warehouse warehouse = Warehouse.builder().warehouseId(UUID.randomUUID()).build();

    @Test
    @DisplayName("record: flushes, then locks the item–warehouse, then sums — in that order")
    void record_flushesBeforeLockingBeforeSumming() {
        when(balanceRepository.sumOnHandQuantity(item.getItemId(), warehouse.getWarehouseId()))
                .thenReturn(new BigDecimal("10"));

        service.record(movement(MovementDirection.OUT, "40"));

        InOrder order = inOrder(balanceRepository);
        order.verify(balanceRepository).flush();
        order.verify(balanceRepository).lockItemWarehouseOnHand(
                item.getItemId().hashCode(), warehouse.getWarehouseId().hashCode());
        order.verify(balanceRepository).sumOnHandQuantity(item.getItemId(), warehouse.getWarehouseId());
    }

    @Test
    @DisplayName("record: OUT 40 ending at 10 started at 50 (FE example)")
    void record_outbound_beforeIsAfterPlusQuantity() {
        when(balanceRepository.sumOnHandQuantity(any(), any())).thenReturn(new BigDecimal("10"));
        StockMovement movement = movement(MovementDirection.OUT, "40");

        service.record(movement);

        assertThat(movement.getBeforeOnHandQuantity()).isEqualByComparingTo("50");
        assertThat(movement.getAfterOnHandQuantity()).isEqualByComparingTo("10");
    }

    @Test
    @DisplayName("record: IN 5 ending at 15 started at 10; emptying to 0 keeps a real 0")
    void record_inboundAndEmptied() {
        when(balanceRepository.sumOnHandQuantity(any(), any()))
                .thenReturn(new BigDecimal("15"), BigDecimal.ZERO);
        StockMovement in = movement(MovementDirection.IN, "5");
        StockMovement emptied = movement(MovementDirection.OUT, "15");

        service.record(in);
        service.record(emptied);

        assertThat(in.getBeforeOnHandQuantity()).isEqualByComparingTo("10");
        assertThat(in.getAfterOnHandQuantity()).isEqualByComparingTo("15");
        assertThat(emptied.getBeforeOnHandQuantity()).isEqualByComparingTo("15");
        assertThat(emptied.getAfterOnHandQuantity()).isNotNull().isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("record: a NONE row (lot status change) moves nothing — before equals after")
    void record_noneDirection_beforeEqualsAfter() {
        when(balanceRepository.sumOnHandQuantity(any(), any())).thenReturn(new BigDecimal("7"));
        StockMovement movement = movement(MovementDirection.NONE, "7");

        service.record(movement);

        assertThat(movement.getBeforeOnHandQuantity()).isEqualByComparingTo("7");
        assertThat(movement.getAfterOnHandQuantity()).isEqualByComparingTo("7");
    }

    @Test
    @DisplayName("recordSplit: one lock + sum, OUT (T, T − q) then IN (T − q, T)")
    void recordSplit_chainsTheTwoRowsAroundTheUnchangedTotal() {
        when(balanceRepository.sumOnHandQuantity(any(), any())).thenReturn(new BigDecimal("10"));
        StockMovement out = movement(MovementDirection.OUT, "4");
        StockMovement in = movement(MovementDirection.IN, "4");

        service.recordSplit(out, in);

        assertThat(out.getBeforeOnHandQuantity()).isEqualByComparingTo("10");
        assertThat(out.getAfterOnHandQuantity()).isEqualByComparingTo("6");
        assertThat(in.getBeforeOnHandQuantity()).isEqualByComparingTo("6");
        assertThat(in.getAfterOnHandQuantity()).isEqualByComparingTo("10");
        verify(balanceRepository, times(1)).sumOnHandQuantity(any(), any());
    }

    private StockMovement movement(MovementDirection direction, String quantity) {
        return StockMovement.builder()
                .item(item)
                .warehouse(warehouse)
                .movementType(direction == MovementDirection.IN ? MovementType.RECEIVE : MovementType.ISSUE)
                .direction(direction)
                .quantity(new BigDecimal(quantity))
                .idempotencyKey("K")
                .build();
    }
}
