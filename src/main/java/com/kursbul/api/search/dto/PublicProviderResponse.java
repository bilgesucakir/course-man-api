package com.kursbul.api.search.dto;

import com.kursbul.api.entity.common.enums.DisabilityType;
import com.kursbul.api.entity.location.enums.AccessibilityFeature;
import com.kursbul.api.entity.provider.enums.ProviderDisabilityApproach;
import com.kursbul.api.entity.provider.enums.ProviderType;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The public page of a provider (doc 18): profile fields the provider wrote for the public, where it is, and its
 * published courses (newest first, at most 50). No phone, email, key people, members or street addresses.
 */
public record PublicProviderResponse(
        UUID id,
        String name,
        ProviderType providerType,
        String description,
        String website,
        Map<String, String> socialLinks,
        String workingHoursText,
        Short ageMin,
        Short ageMax,
        String activitiesText,
        Integer activeAthleteCount,
        Boolean worksWithDisabilities,
        ProviderDisabilityApproach disabilityApproach,
        List<DisabilityType> disabilityTypes,
        String staffExperienceText,
        String disabilityNotes,
        String disabilityOtherText,
        List<VenueResponse> venues,
        List<PlaceResponse> serviceAreas,
        long publishedCourseCount,
        List<CourseCardResponse> courses) {

    /** A venue, shown by place only (no address, no coordinates). */
    public record VenueResponse(PlaceResponse place, boolean primary, Map<AccessibilityFeature, Boolean> accessibility,
                                String otherAccessibilityText) {
    }
}
