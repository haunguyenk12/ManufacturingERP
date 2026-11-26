package com.erp.manufacturing.module.uom.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UomCreateRequest(
        @NotBlank @Size(max = 20) String code,
        @Schema(description = "Legacy single name. Optional when nameVi or nameEn is sent: it then defaults "
                + "to nameVi, else nameEn.")
        @Size(max = 100) String name,
        String description,
        @Schema(description = "Vietnamese display name (FX-1126)", example = "Bộ")
        @Size(max = 100) String nameVi,
        @Schema(description = "English display name (FX-1126)", example = "Set")
        @Size(max = 100) String nameEn
) {}
