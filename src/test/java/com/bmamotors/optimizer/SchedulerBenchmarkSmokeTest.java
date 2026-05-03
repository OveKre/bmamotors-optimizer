package com.bmamotors.optimizer;

import static org.assertj.core.api.Assertions.assertThat;

import com.bmamotors.optimizer.benchmark.BenchmarkScenarioFactory;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.service.SchedulerOptimizationService;
import org.junit.jupiter.api.Test;

class SchedulerBenchmarkSmokeTest {

  private final SchedulerOptimizationService schedulerOptimizationService =
      new SchedulerOptimizationService();

  @Test
  void completesDefaultBenchmarkScenarios() {
    for (BenchmarkScenarioFactory.BenchmarkScenario scenario :
        BenchmarkScenarioFactory.defaultScenarios()) {
      OptimizationResult result = schedulerOptimizationService.optimize(scenario.request());
      assertThat(result.metrics().totalTasks()).isEqualTo(scenario.request().newTasks().size());
      assertThat(result.metrics().runtimeMillis()).isGreaterThanOrEqualTo(0);
      assertThat(result.metrics().evaluatedPlacements()).isPositive();
    }
  }
}
