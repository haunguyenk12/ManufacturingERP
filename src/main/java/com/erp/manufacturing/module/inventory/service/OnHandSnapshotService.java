package com.erp.manufacturing.module.inventory.service;

import com.erp.manufacturing.module.inventory.domain.StockMovement;
import com.erp.manufacturing.module.inventory.repository.StockBalanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * FX-1126: stamps each new ledger row with the physical on-hand of its item in its warehouse (every lot, any
 * lot status) right before and right after the row, in the transaction that writes it.
 *
 * <p>Call it after the row's balance change is applied and before the row is saved. The order inside is
 * load-bearing:
 * <ol>
 *   <li><b>flush</b> — this transaction's balance updates reach the database, taking their row locks first.
 *       Taking the advisory lock before them could deadlock against a transaction that holds one of those
 *       rows and waits for the advisory lock;</li>
 *   <li><b>advisory lock</b> on (item, warehouse), held to commit — a movement on another lot of the same
 *       item–warehouse waits here, so the next sum sees its committed result instead of its old state;</li>
 *   <li><b>sum</b> — that is {@code after}; {@code before = after − signedQuantity}.</li>
 * </ol>
 * Consecutive rows of one item–warehouse therefore chain: each row's {@code before} is the previous row's
 * {@code after}.
 */
@Service
@RequiredArgsConstructor
public class OnHandSnapshotService {

    private final StockBalanceRepository balanceRepository;

    public void record(StockMovement movement) {
        BigDecimal after = currentOnHand(movement);
        movement.recordOnHand(after.subtract(movement.signedQuantity()), after);
    }

    /**
     * A lot split writes OUT on the parent and IN on the child after both balances changed; the item–warehouse
     * total is the same before and after. The two rows still chain: {@code out = (T, T − q)},
     * {@code in = (T − q, T)}.
     */
    public void recordSplit(StockMovement out, StockMovement in) {
        BigDecimal total = currentOnHand(in);
        BigDecimal between = total.subtract(in.signedQuantity());
        out.recordOnHand(between.subtract(out.signedQuantity()), between);
        in.recordOnHand(between, total);
    }

    private BigDecimal currentOnHand(StockMovement movement) {
        UUID itemId = movement.getItem().getItemId();
        UUID warehouseId = movement.getWarehouse().getWarehouseId();
        balanceRepository.flush();
        balanceRepository.lockItemWarehouseOnHand(itemId.hashCode(), warehouseId.hashCode());
        return balanceRepository.sumOnHandQuantity(itemId, warehouseId);
    }
}
