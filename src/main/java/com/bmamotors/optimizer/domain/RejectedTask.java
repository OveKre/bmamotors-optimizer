package com.bmamotors.optimizer.domain;

import java.util.List;

public record RejectedTask(
    String taskId, String title, int priority, List<ConstraintViolationDetail> violations) {}
