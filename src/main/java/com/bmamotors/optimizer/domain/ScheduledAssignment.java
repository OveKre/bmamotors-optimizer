package com.bmamotors.optimizer.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ScheduledAssignment(
    String taskId,
    String title,
    int priority,
    String bayId,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    LocalTime reservedUntil,
    List<String> appliedHeuristics,
    double scoreContribution) {}
