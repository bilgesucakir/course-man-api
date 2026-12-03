package com.kursbul.api.location.dto;

import com.kursbul.api.entity.location.enums.AccessibilityFeature;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record LocationResponse(
        UUID id,
        int version,
        String label,
        String addressLine,
        boolean showExactAddress,
        int districtId,
        String districtName,
        int cityId,
        String cityName,
        Integer neighborhoodId,
        String neighborhoodName,
        Double latitude,
        Double longitude,
        boolean primary,
        Map<AccessibilityFeature, Boolean> accessibility,
        String otherAccessibilityText,
        List<TransitStopResponse> transitStops,
        Instant createdAt,
        Instant updatedAt) {
}
