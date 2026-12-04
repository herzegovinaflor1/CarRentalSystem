package com.rental.domain;

import com.rental.exception.InvalidReservationException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDateTime;
import java.util.Objects;

@Embeddable
public class TimeRange {

    @Column(name = "start_time", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime end;

    protected TimeRange() {
    }

    public TimeRange(LocalDateTime start, LocalDateTime end) {
        Objects.requireNonNull(start, "Start time must not be null");
        Objects.requireNonNull(end, "End time must not be null");
        if (!end.isAfter(start)) {
            throw new InvalidReservationException("End time must be strictly after start time");
        }
        this.start = start;
        this.end = end;
    }

    public static TimeRange ofDays(LocalDateTime start, int days) {
        Objects.requireNonNull(start, "Start time must not be null");
        if (days <= 0) {
            throw new InvalidReservationException("Rental duration must be at least 1 day");
        }
        return new TimeRange(start, start.plusDays(days));
    }

    public boolean overlapsWith(TimeRange other) {
        Objects.requireNonNull(other, "Other time range must not be null");
        return this.start.isBefore(other.end) && this.end.isAfter(other.start);
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeRange that)) return false;
        return Objects.equals(start, that.start) && Objects.equals(end, that.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }
}
