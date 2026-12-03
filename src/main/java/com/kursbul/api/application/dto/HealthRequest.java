package com.kursbul.api.application.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Height, weight and support needs, SPORTS applications only (docs 03 and 07: possibly special-category data). */
public record HealthRequest(
        @NotNull @Min(50) @Max(250) Integer heightCm,
        @NotNull @DecimalMin("10.0") @DecimalMax("300.0") @Digits(integer = 3, fraction = 1) BigDecimal weightKg,
        @NotNull Boolean hasSupportNeeds,
        @Size(max = 1000) String supportNeedsText) {

    @Override
    public String toString() {
        return "HealthRequest[hidden]";
    }
}
