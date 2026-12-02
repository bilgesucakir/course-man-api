package com.courseman.api.course.dto;

import java.time.LocalTime;

/** One weekly meeting of a course. */
public record ScheduleSlotResponse(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
