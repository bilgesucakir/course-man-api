package com.kursbul.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Limits of the public course map ({@code kursbul.map.*}, doc 18): at most {@code maxPins} pins and {@code maxCourses}
 * courses in one answer, so the map cannot be used to dump the catalogue in one call. Tests lower them.
 */
@ConfigurationProperties("kursbul.map")
public record MapProperties(
        @DefaultValue("300") int maxPins,
        @DefaultValue("1000") int maxCourses) {

    public MapProperties {
        if (maxPins < 1 || maxCourses < 1) {
            throw new IllegalArgumentException("kursbul.map.max-pins and max-courses must be at least 1");
        }
    }
}
