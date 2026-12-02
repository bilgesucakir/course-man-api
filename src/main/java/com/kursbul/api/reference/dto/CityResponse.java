package com.kursbul.api.reference.dto;

/** A city (il). Sorted by plate code. */
public record CityResponse(Integer id, String slug, String name, Short plateCode) {
}
