package com.courseman.api.entity.stats.enums;

/**
 * Age bucket of a search in {@code demand_daily} (doc 12, section 13). The doc names the buckets
 * {@code UNDER_6, 6_9, 10_12, 13_15, 16_17, 18_PLUS, ANY}; Java identifiers cannot start with a digit,
 * so the stored values carry an {@code AGE_} prefix for the numeric ones.
 */
public enum AgeBand {
    UNDER_6,
    AGE_6_9,
    AGE_10_12,
    AGE_13_15,
    AGE_16_17,
    AGE_18_PLUS,
    ANY
}
