package com.courseman.api.reference.dto;

/** A disability type with its labels, e.g. VISUAL / Görme / Visual. */
public record DisabilityTypeResponse(String type, String nameTr, String nameEn) {
}
