package com.bmamotors.optimizer.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record OptimizationRequest(
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate,
    @Min(15) @Max(120) Integer slotMinutes,
    @Min(0) @Max(120) Integer bufferMinutes,
    @NotNull LocalTime workingDayStart,
    @NotNull LocalTime workingDayEnd,
    Set<LocalDate> blockedDates,
    @NotEmpty List<@Valid RepairBayResource> bays,
    List<@Valid ExistingBooking> existingBookings,
    @NotEmpty List<@Valid ServiceTask> newTasks,
    @Min(100) @Max(100000) Integer searchNodeLimit) {

  public OptimizationRequest {
    slotMinutes = slotMinutes == null ? 30 : slotMinutes;
    bufferMinutes = bufferMinutes == null ? 15 : bufferMinutes;
    blockedDates = blockedDates == null ? Set.of() : Set.copyOf(blockedDates);
    existingBookings = existingBookings == null ? List.of() : List.copyOf(existingBookings);
    searchNodeLimit = searchNodeLimit == null ? 20000 : searchNodeLimit;
  }
}
