package com.kursbul.api.config;

import java.time.Period;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * How long personal data is kept before the nightly clean-up deletes it ({@code kursbul.retention.*}, docs/07-privacy-kvkk.md).
 * The job itself runs only when {@code kursbul.stats.jobs-enabled=true} (profile prod), like the other scheduled jobs.
 * Periods are written like {@code 2y}, {@code 90d} or {@code ISO P2Y}; "2 years" is counted on the calendar in Europe/Istanbul.
 *
 * @param endedApplications rejected, withdrawn and course-deleted applications are deleted this long after they ended (default 2 years)
 * @param notifications     in-app notifications are deleted this long after they were created (default 90 days)
 * @param activityLog       activity log entries are deleted this long after they were written (default 2 years)
 * @param chatThreads       chat threads (with their messages) are deleted this long after the last message (default 2 years)
 * @param expiredCodes      one-time codes are deleted this long after they expired (default 1 day); a pending new email address goes with them
 * @param batchSize         rows deleted per statement (and per transaction), so a big backlog never holds one long transaction
 * @param cron              Spring cron (seconds first), evaluated in the Europe/Istanbul time zone (default 04:15 every night)
 */
@ConfigurationProperties("kursbul.retention")
public record RetentionProperties(
        @DefaultValue("2y") Period endedApplications,
        @DefaultValue("90d") Period notifications,
        @DefaultValue("2y") Period activityLog,
        @DefaultValue("2y") Period chatThreads,
        @DefaultValue("1d") Period expiredCodes,
        @DefaultValue("1000") int batchSize,
        @DefaultValue("0 15 4 * * *") String cron) {
}
