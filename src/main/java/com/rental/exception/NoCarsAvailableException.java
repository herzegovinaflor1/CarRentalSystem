package com.rental.exception;

import com.rental.domain.CarType;
import com.rental.domain.TimeRange;

import java.util.UUID;

public class NoCarsAvailableException extends RuntimeException {
    public NoCarsAvailableException(CarType carType, TimeRange timeRange) {
        super(String.format("No %s available from %s to %s", carType, timeRange.getStart(), timeRange.getEnd()));
    }

    public NoCarsAvailableException(UUID carUuid, TimeRange timeRange) {
        super(String.format("Car %s is not available from %s to %s", carUuid, timeRange.getStart(), timeRange.getEnd()));
    }
}
