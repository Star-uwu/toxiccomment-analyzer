package com.toxiccomment.service;

import com.toxiccomment.exception.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/** Диапазон [from, to) в UTC из включительных дат. Пустые границы = без ограничения. */
public record DateRange(Instant from, Instant to) {
    public static DateRange of(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "Дата начала позже даты окончания");
        }
        Instant f = from == null ? Instant.EPOCH : from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant t = to == null ? Instant.now().plus(1, ChronoUnit.DAYS) : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return new DateRange(f, t);
    }
}
