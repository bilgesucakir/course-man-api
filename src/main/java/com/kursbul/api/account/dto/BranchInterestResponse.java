package com.kursbul.api.account.dto;

import com.kursbul.api.entity.reference.enums.CourseType;

/** A branch the account is interested in. */
public record BranchInterestResponse(Integer id, String slug, String nameTr, String nameEn, CourseType type) {
}
