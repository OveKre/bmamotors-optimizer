package com.bmamotors.optimizer.domain;

public record OptimizationMetrics(
    int scheduledCount,
    int rejectedCount,
    int totalTasks,
    double occupancyRate,
    double averageGapMinutes,
    long evaluatedPlacements,
    long backtrackCount,
    long exploredNodes,
    long runtimeMillis,
    boolean nodeLimitReached,
    double score) {}
