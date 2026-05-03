package com.bmamotors.optimizer;

import static org.assertj.core.api.Assertions.assertThat;

import com.bmamotors.optimizer.domain.ExistingBooking;
import com.bmamotors.optimizer.domain.OptimizationRequest;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.domain.RepairBayResource;
import com.bmamotors.optimizer.domain.ScheduledAssignment;
import com.bmamotors.optimizer.domain.ServiceTask;
import com.bmamotors.optimizer.service.SchedulerOptimizationService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SchedulerOptimizationServiceTest {

  private final SchedulerOptimizationService schedulerOptimizationService =
      new SchedulerOptimizationService();

  @Test
  void schedulesSimpleTaskIntoFirstAvailableSlot() {
    OptimizationRequest request =
        baseRequest(
            List.of(
                new ServiceTask(
                    "task-1",
                    "Brake service",
                    60,
                    true,
                    8,
                    LocalDate.of(2026, 5, 4),
                    null,
                    null,
                    null,
                    null,
                    Set.of("BRAKES"))),
            List.of());

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.assignments()).hasSize(1);
    ScheduledAssignment assignment = result.assignments().getFirst();
    assertThat(assignment.bayId()).isEqualTo("lift-1");
    assertThat(assignment.date()).isEqualTo(LocalDate.of(2026, 5, 4));
    assertThat(assignment.startTime()).isEqualTo(LocalTime.of(9, 0));
    assertThat(result.rejectedTasks()).isEmpty();
  }

  @Test
  void rejectsTaskWhenNoCompatibleLiftBayExists() {
    OptimizationRequest request =
        new OptimizationRequest(
            LocalDate.of(2026, 5, 4),
            LocalDate.of(2026, 5, 4),
            30,
            15,
            LocalTime.of(9, 0),
            LocalTime.of(18, 0),
            Set.of(),
            List.of(
                new RepairBayResource(
                    "general-1", "General 1", false, Set.of("DIAGNOSTICS"), true)),
            List.of(),
            List.of(
                new ServiceTask(
                    "task-1",
                    "Lift only",
                    30,
                    true,
                    10,
                    null,
                    null,
                    null,
                    null,
                    null,
                    Set.of("BRAKES"))),
            5000);

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.assignments()).isEmpty();
    assertThat(result.rejectedTasks()).hasSize(1);
    assertThat(result.rejectedTasks().getFirst().violations().getFirst().code())
        .isEqualTo("NO_FEASIBLE_SLOT");
  }

  @Test
  void avoidsOverlapWithExistingBookingAndMovesTaskLater() {
    OptimizationRequest request =
        baseRequest(
            List.of(
                new ServiceTask(
                    "task-1",
                    "Lift repair",
                    60,
                    true,
                    9,
                    LocalDate.of(2026, 5, 4),
                    null,
                    null,
                    LocalTime.of(9, 0),
                    LocalTime.of(14, 0),
                    Set.of("BRAKES"))),
            List.of(
                new ExistingBooking(
                    "existing-1", "lift-1", LocalDate.of(2026, 5, 4), LocalTime.of(9, 0), 90, 15)));

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.assignments()).hasSize(1);
    assertThat(result.assignments().getFirst().startTime()).isEqualTo(LocalTime.of(11, 0));
  }

  @Test
  void preservesScarceLiftResourcesForConstrainedTasks() {
    OptimizationRequest request =
        baseRequest(
            List.of(
                new ServiceTask(
                    "flexible-task",
                    "Flexible diagnostics",
                    60,
                    false,
                    6,
                    null,
                    null,
                    null,
                    LocalTime.of(9, 0),
                    LocalTime.of(12, 0),
                    Set.of("DIAGNOSTICS")),
                new ServiceTask(
                    "lift-task",
                    "Lift critical",
                    60,
                    true,
                    10,
                    null,
                    null,
                    null,
                    LocalTime.of(9, 0),
                    LocalTime.of(12, 0),
                    Set.of("BRAKES"))),
            List.of());

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.assignments()).hasSize(2);
    assertThat(result.assignments())
        .extracting(ScheduledAssignment::bayId)
        .containsExactlyInAnyOrder("general-1", "lift-1");
  }

  @Test
  void honorsCapabilityAndDateWindows() {
    OptimizationRequest request =
        baseRequest(
            List.of(
                new ServiceTask(
                    "task-1",
                    "Diagnostics windowed",
                    30,
                    false,
                    7,
                    LocalDate.of(2026, 5, 5),
                    LocalDate.of(2026, 5, 5),
                    LocalDate.of(2026, 5, 5),
                    LocalTime.of(10, 0),
                    LocalTime.of(12, 0),
                    Set.of("DIAGNOSTICS"))),
            List.of());

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.assignments()).hasSize(1);
    assertThat(result.assignments().getFirst().date()).isEqualTo(LocalDate.of(2026, 5, 5));
    assertThat(result.assignments().getFirst().startTime()).isAfterOrEqualTo(LocalTime.of(10, 0));
  }

  @Test
  void reportsMetricsForScheduledAndRejectedWork() {
    OptimizationRequest request =
        baseRequest(
            List.of(
                new ServiceTask(
                    "task-1",
                    "Schedulable",
                    30,
                    false,
                    5,
                    null,
                    null,
                    null,
                    null,
                    null,
                    Set.of("DIAGNOSTICS")),
                new ServiceTask(
                    "task-2",
                    "Impossible",
                    30,
                    true,
                    10,
                    null,
                    null,
                    null,
                    null,
                    null,
                    Set.of("ENGINE"))),
            List.of());

    OptimizationResult result = schedulerOptimizationService.optimize(request);

    assertThat(result.metrics().totalTasks()).isEqualTo(2);
    assertThat(result.metrics().scheduledCount()).isEqualTo(1);
    assertThat(result.metrics().rejectedCount()).isEqualTo(1);
    assertThat(result.metrics().evaluatedPlacements()).isPositive();
  }

  private OptimizationRequest baseRequest(
      List<ServiceTask> tasks, List<ExistingBooking> existingBookings) {
    return new OptimizationRequest(
        LocalDate.of(2026, 5, 4),
        LocalDate.of(2026, 5, 5),
        30,
        15,
        LocalTime.of(9, 0),
        LocalTime.of(18, 0),
        Set.of(),
        List.of(
            new RepairBayResource("lift-1", "Lift 1", true, Set.of("BRAKES", "DIAGNOSTICS"), true),
            new RepairBayResource("general-1", "General 1", false, Set.of("DIAGNOSTICS"), true)),
        existingBookings,
        tasks,
        10000);
  }
}
