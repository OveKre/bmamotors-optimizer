package com.bmamotors.optimizer.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record ServiceTask(
    @NotBlank String taskId,
    @NotBlank String title,
    @Positive int durationMinutes,
    boolean requiresLift,
    @Min(1) @Max(10) Integer priority,
    LocalDate preferredDate,
    LocalDate earliestDate,
    LocalDate latestDate,
    LocalTime earliestStartTime,
    LocalTime latestEndTime,
    Set<String> requiredCapabilities) {

  public ServiceTask {
    priority = priority == null ? 5 : priority;
    requiredCapabilities =
        requiredCapabilities == null ? Set.of() : Set.copyOf(requiredCapabilities);
  }
}
