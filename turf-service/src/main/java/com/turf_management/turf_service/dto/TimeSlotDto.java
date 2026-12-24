package com.turf_management.turf_service.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public class TimeSlotDto {

    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;

    public TimeSlotDto() {
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }
}
