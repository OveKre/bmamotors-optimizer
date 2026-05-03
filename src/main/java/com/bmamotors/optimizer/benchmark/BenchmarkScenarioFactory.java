package com.bmamotors.optimizer.benchmark;

import com.bmamotors.optimizer.domain.ExistingBooking;
import com.bmamotors.optimizer.domain.OptimizationRequest;
import com.bmamotors.optimizer.domain.RepairBayResource;
import com.bmamotors.optimizer.domain.ServiceTask;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BenchmarkScenarioFactory {

  private BenchmarkScenarioFactory() {}

  public static List<BenchmarkScenario> defaultScenarios() {
    return List.of(
        buildScenario("small", 3, 6, 10, 4),
        buildScenario("medium", 5, 10, 40, 14),
        buildScenario("large", 7, 18, 120, 50));
  }

  public static BenchmarkScenario buildScenario(
      String name, int dayCount, int bayCount, int taskCount, int existingBookingCount) {
    LocalDate startDate = LocalDate.of(2026, 5, 4);
    LocalDate endDate = startDate.plusDays(dayCount - 1L);
    List<RepairBayResource> bays = new ArrayList<>();
    for (int index = 0; index < bayCount; index++) {
      boolean hasLift = index % 3 != 2;
      Set<String> capabilities = hasLift ? Set.of("BRAKES", "DIAGNOSTICS") : Set.of("DIAGNOSTICS");
      bays.add(new RepairBayResource("bay-" + index, "Bay " + index, hasLift, capabilities, true));
    }

    List<ExistingBooking> existingBookings = new ArrayList<>();
    for (int index = 0; index < existingBookingCount; index++) {
      int dateIndex = index % dayCount;
      int bayIndex = (index / dayCount) % bayCount;
      LocalDate date = startDate.plusDays(dateIndex);
      String bayId = bays.get(bayIndex).bayId();
      int slotCycle = (index / Math.max(1, dayCount * bayCount)) * 2;
      LocalTime startTime = LocalTime.of(9, 0).plusMinutes(slotCycle * 30L);
      existingBookings.add(
          new ExistingBooking(
              "existing-" + index, bayId, date, startTime, index % 2 == 0 ? 60 : 90, 15));
    }

    List<ServiceTask> tasks = new ArrayList<>();
    for (int index = 0; index < taskCount; index++) {
      boolean requiresLift = index % 4 != 0;
      Set<String> requiredCapabilities = requiresLift ? Set.of("BRAKES") : Set.of("DIAGNOSTICS");
      LocalDate preferredDate = startDate.plusDays(index % dayCount);
      tasks.add(
          new ServiceTask(
              "task-" + index,
              "Task " + index,
              switch (index % 4) {
                case 0 -> 30;
                case 1 -> 60;
                case 2 -> 90;
                default -> 120;
              },
              requiresLift,
              1 + (index % 10),
              preferredDate,
              startDate,
              endDate,
              LocalTime.of(9, 0),
              LocalTime.of(18, 0),
              requiredCapabilities));
    }

    OptimizationRequest request =
        new OptimizationRequest(
            startDate,
            endDate,
            30,
            15,
            LocalTime.of(9, 0),
            LocalTime.of(18, 0),
            Set.of(),
            bays,
            existingBookings,
            tasks,
            30000);

    return new BenchmarkScenario(name, request);
  }

  public record BenchmarkScenario(String name, OptimizationRequest request) {}
}
