package com.courseman.api.location.dto;

import com.courseman.api.entity.location.enums.AccessibilityFeature;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record LocationResponse(
        UUID id,
        int version,
        String label,
        String addressLine,
        int districtId,
        String districtName,
        int cityId,
        String cityName,
        Integer neighborhoodId,
        String neighborhoodName,
        double latitude,
        double longitude,
        boolean primary,
        Map<AccessibilityFeature, Boolean> accessibility,
        String otherAccessibilityText,
        List<TransitStopResponse> transitStops,
        Instant createdAt,
        Instant updatedAt) {
}
