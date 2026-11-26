package com.erp.manufacturing.module.uom.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record UomResponse(
        UUID uomId,
        String code,
        String name,
        String description,
        String status,
        Instant createdAt,
        Instant updatedAt,
        @Schema(description = "Vietnamese display name; null when not translated (FX-1126)")
        String nameVi,
        @Schema(description = "English display name; null when not translated (FX-1126)")
        String nameEn
) {}
