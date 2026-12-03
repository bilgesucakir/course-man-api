package com.kursbul.api.stats.dto;

import com.kursbul.api.stats.service.StatsPeriod;
import java.time.LocalDate;

/** A period of whole local days, both ends included. */
public record PeriodResponse(LocalDate from, LocalDate to) {

    public static PeriodResponse of(StatsPeriod p) {
        return new PeriodResponse(p.from(), p.to());
    }
}
