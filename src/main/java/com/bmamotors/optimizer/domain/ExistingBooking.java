package com.bmamotors.optimizer.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.LocalTime;

public record ExistingBooking(
    @NotBlank String bookingId,
    @NotBlank String bayId,
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @Positive int durationMinutes,
    Integer bufferMinutes) {

  public ExistingBooking {
    bufferMinutes = bufferMinutes == null ? 0 : bufferMinutes;
  }
}
