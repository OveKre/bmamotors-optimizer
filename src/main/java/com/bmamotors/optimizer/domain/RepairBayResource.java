package com.bmamotors.optimizer.domain;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record RepairBayResource(
    @NotBlank String bayId,
    @NotBlank String name,
    boolean hasLift,
    Set<String> capabilities,
    boolean active) {

  public RepairBayResource {
    capabilities = capabilities == null ? Set.of() : Set.copyOf(capabilities);
  }
}
