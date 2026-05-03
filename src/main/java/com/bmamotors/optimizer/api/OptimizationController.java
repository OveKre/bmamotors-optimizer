package com.bmamotors.optimizer.api;

import com.bmamotors.optimizer.domain.OptimizationRequest;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.service.SchedulerOptimizationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/schedule")
public class OptimizationController {

  private final SchedulerOptimizationService schedulerOptimizationService;

  public OptimizationController(SchedulerOptimizationService schedulerOptimizationService) {
    this.schedulerOptimizationService = schedulerOptimizationService;
  }

  @PostMapping("/optimize")
  public ResponseEntity<OptimizationResult> optimize(
      @Valid @RequestBody OptimizationRequest request) {
    return ResponseEntity.ok(schedulerOptimizationService.optimize(request));
  }
}
