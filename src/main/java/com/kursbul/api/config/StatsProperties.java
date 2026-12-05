package com.kursbul.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the anonymous tracking jobs ({@code kursbul.stats.*}, docs/22-api-stats-and-activity.md).
 *
 * @param jobsEnabled          runs the nightly job (search_log into demand_daily, then the retention delete). Off by default and
 *                             in tests; on in profile prod. Several instances may run it: it is idempotent.
 * @param searchLogRetentionDays raw search_log rows older than this many days are deleted (default 30; keep it above catchUpDays)
 * @param catchUpDays          how many finished days the nightly job (re)aggregates, so a missed night is made up
 * @param aggregationCron      Spring cron (seconds first), evaluated in the Europe/Istanbul time zone
 * @param monthlySummaryCron   Spring cron of the monthly summary email job (default: 06:00 on the 1st of each month, Europe/Istanbul). Runs only when jobsEnabled
 */
@ConfigurationProperties("kursbul.stats")
public record StatsProperties(
        @DefaultValue("false") boolean jobsEnabled,
        @DefaultValue("30") int searchLogRetentionDays,
        @DefaultValue("3") int catchUpDays,
        @DefaultValue("0 30 3 * * *") String aggregationCron,
        @DefaultValue("0 0 6 1 * *") String monthlySummaryCron) {
}
