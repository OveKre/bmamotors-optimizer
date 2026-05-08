package com.bmamotors.optimizer.domain;

import java.util.Set;

public record ServiceTemplate(
    String id,
    String label,
    int defaultDurationMinutes,
    boolean requiresLift,
    Set<String> requiredCapabilities,
    int defaultPriority) {

  public ServiceTemplate {
    requiredCapabilities =
        requiredCapabilities == null ? Set.of() : Set.copyOf(requiredCapabilities);
  }
}
