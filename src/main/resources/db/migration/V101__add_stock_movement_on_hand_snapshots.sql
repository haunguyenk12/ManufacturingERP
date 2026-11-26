-- V101__add_stock_movement_on_hand_snapshots.sql
-- FX-1126 (FE_REQUEST_MOVEMENT_ON_HAND_SNAPSHOTS_2026-11-26_v2): physical on-hand of the item in the
-- warehouse (every lot, any lot status) right before and right after each ledger row, captured in the
-- same transaction that writes the row.
--
-- Numbered V101, not V98: the unmerged branches feature/RV-1-security-ops and feature/RV-2-master-data
-- already hold V97-V99.
--
-- No backfill (FE §5 Q2): rows written before this migration stay NULL — there is no reliable source to
-- rebuild them from (the ledger does not go back to an opening balance for every position). The pair is
-- either both present or both absent.

ALTER TABLE stock_movements
    ADD COLUMN before_on_hand_quantity NUMERIC(19, 6),
    ADD COLUMN after_on_hand_quantity  NUMERIC(19, 6),
    ADD CONSTRAINT chk_stock_movements_on_hand_snapshot_pair
        CHECK ((before_on_hand_quantity IS NULL) = (after_on_hand_quantity IS NULL)),
    ADD CONSTRAINT chk_stock_movements_on_hand_snapshot_non_negative
        CHECK (before_on_hand_quantity >= 0 AND after_on_hand_quantity >= 0);
