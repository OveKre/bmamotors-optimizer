package com.bmamotors.optimizer.benchmark;

import com.bmamotors.optimizer.domain.OptimizationMetrics;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.service.SchedulerOptimizationService;
import java.util.List;

public final class OptimizerBenchmarkRunner {

  private OptimizerBenchmarkRunner() {}

  public static void main(String[] args) {
    SchedulerOptimizationService service = new SchedulerOptimizationService();
    List<BenchmarkScenarioFactory.BenchmarkScenario> scenarios =
        BenchmarkScenarioFactory.defaultScenarios();

    System.out.println(
        "| Scenario | Scheduled | Rejected | Runtime (ms) | Placements | Backtracks | Occupancy % |");
    System.out.println("| --- | ---: | ---: | ---: | ---: | ---: | ---: |");
    for (BenchmarkScenarioFactory.BenchmarkScenario scenario : scenarios) {
      OptimizationResult result = service.optimize(scenario.request());
      OptimizationMetrics metrics = result.metrics();
      System.out.printf(
          "| %s | %d | %d | %d | %d | %d | %.2f |%n",
          scenario.name(),
          metrics.scheduledCount(),
          metrics.rejectedCount(),
          metrics.runtimeMillis(),
          metrics.evaluatedPlacements(),
          metrics.backtrackCount(),
          metrics.occupancyRate());
    }
  }
}
