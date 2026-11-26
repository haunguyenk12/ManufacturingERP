package com.erp.manufacturing.module.uom.dto;

import jakarta.validation.constraints.Size;

/**
 * {@code code} is deliberately absent — it is immutable after creation (spec §3.1). A field simply
 * not existing on this DTO is the contract, not a runtime check: there is no value to reject.
 *
 * <p>Every field is optional: an absent ({@code null}) field keeps its stored value, so a PATCH of only
 * {@code nameEn} leaves {@code nameVi}, {@code name} and {@code code} as they were (FX-1126).
 */
public record UomUpdateRequest(
        @Size(max = 100) String name,
        String description,
        @Size(max = 100) String nameVi,
        @Size(max = 100) String nameEn
) {}
