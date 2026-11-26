-- V100__add_uom_bilingual_names.sql
-- FX-1126 (FE_REQUEST_UOM_BILINGUAL_2026-11-26): a Vietnamese and an English display name per UOM,
-- read and written independently of each other.
--
-- Numbered V100, not V97: the unmerged branches feature/RV-1-security-ops and feature/RV-2-master-data
-- already hold V97-V99.
--
-- Both columns are nullable and NOT backfilled from `name`: an existing name may be in either language,
-- so copying it into one of them would guess. Rows written before this migration keep `name`, which
-- clients fall back to (chosen language -> name -> code). `name` stays NOT NULL for older clients.

ALTER TABLE uoms
    ADD COLUMN name_vi VARCHAR(100),
    ADD COLUMN name_en VARCHAR(100);
