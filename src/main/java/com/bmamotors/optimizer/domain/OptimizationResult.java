package com.bmamotors.optimizer.domain;

import java.util.List;

public record OptimizationResult(
    List<ScheduledAssignment> assignments,
    List<RejectedTask> rejectedTasks,
    OptimizationMetrics metrics) {}
