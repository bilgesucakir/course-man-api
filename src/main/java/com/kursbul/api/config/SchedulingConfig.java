package com.kursbul.api.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} only when {@code kursbul.stats.jobs-enabled=true} (profile prod). Tests never schedule anything. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "kursbul.stats", name = "jobs-enabled", havingValue = "true")
public class SchedulingConfig {
}
