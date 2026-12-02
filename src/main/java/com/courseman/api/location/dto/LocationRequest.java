package com.courseman.api.location.dto;

import com.courseman.api.entity.location.enums.AccessibilityFeature;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Create and full update of a location (doc 15). {@code version} is required on update and ignored on create.
 * {@code accessibility} must answer every feature with true or false (otherwise 400 ACCESSIBILITY_INCOMPLETE).
 * The coordinates must lie inside Turkey (400 LOCATION_OUTSIDE_TURKEY).
 */
public record LocationRequest(
        Integer version,
        @Size(max = 100) String label,
        @NotBlank @Size(max = 300) String addressLine,
        @NotNull Integer districtId,
        Integer neighborhoodId,
        @NotNull Double latitude,
        @NotNull Double longitude,
        Boolean primary,
        Map<AccessibilityFeature, Boolean> accessibility,
        @Size(max = 500) String otherAccessibilityText) {
}
