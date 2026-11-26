package com.erp.manufacturing.module.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * {@code traceId}/{@code createdBy}/{@code createdByUsername} (G4-4, R12) are server-recorded:
 * {@code traceId} is the business trace persisted on the ledger row (not the {@code X-Trace-Id} header,
 * error-handling.md §5.1), {@code createdBy} the authenticated actor. All three are {@code null} on
 * rows written before they were recorded, or by a flow with no request user.
 */
public record StockMovementResponse(
        UUID movementId,
        UUID itemId,
        UUID warehouseId,
        UUID lotId,
        String lotCode,
        String movementType,
        String direction,
        BigDecimal quantity,
        String reason,
        String referenceType,
        String referenceId,
        String idempotencyKey,
        Instant createdAt,
        String traceId,
        UUID createdBy,
        String createdByUsername,
        @Schema(description = "Physical on-hand of the item in the warehouse (every lot, any lot status) right "
                + "before this movement, recorded when it was written (FX-1126). Null on movements written "
                + "before the snapshot existed; then afterOnHandQuantity is null too.")
        BigDecimal beforeOnHandQuantity,
        @Schema(description = "Same scope right after this movement: beforeOnHandQuantity + quantity for IN, "
                + "− quantity for OUT, unchanged for NONE. Null exactly when beforeOnHandQuantity is null.")
        BigDecimal afterOnHandQuantity
) {}
