package com.bmamotors.optimizer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bmamotors.optimizer.api.OptimizationController;
import com.bmamotors.optimizer.domain.OptimizationMetrics;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.domain.ScheduledAssignment;
import com.bmamotors.optimizer.service.SchedulerOptimizationService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OptimizationController.class)
class OptimizationControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private SchedulerOptimizationService schedulerOptimizationService;

  @Test
  void returnsOptimizedSchedule() throws Exception {
    OptimizationResult result =
        new OptimizationResult(
            List.of(
                new ScheduledAssignment(
                    "task-1",
                    "Brake job",
                    10,
                    "lift-1",
                    LocalDate.of(2026, 5, 4),
                    LocalTime.of(9, 0),
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 30),
                    List.of("most-constrained-first"),
                    120.0)),
            List.of(),
            new OptimizationMetrics(1, 0, 1, 20.0, 0.0, 4, 1, 3, 12, false, 120.0));

    when(schedulerOptimizationService.optimize(any())).thenReturn(result);

    mockMvc
        .perform(
            post("/api/v1/schedule/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "startDate": "2026-05-04",
                      "endDate": "2026-05-04",
                      "slotMinutes": 30,
                      "bufferMinutes": 15,
                      "workingDayStart": "09:00:00",
                      "workingDayEnd": "18:00:00",
                      "bays": [
                        {"bayId":"lift-1","name":"Lift 1","hasLift":true,"capabilities":["BRAKES"],"active":true}
                      ],
                      "newTasks": [
                        {
                          "taskId":"task-1",
                          "title":"Brake job",
                          "durationMinutes":60,
                          "requiresLift":true,
                          "priority":10,
                          "requiredCapabilities":["BRAKES"]
                        }
                      ]
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.assignments[0].taskId").value("task-1"))
        .andExpect(jsonPath("$.metrics.scheduledCount").value(1));
  }

  @Test
  void returnsBadRequestForInvalidPayload() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/schedule/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "startDate": "2026-05-04",
                      "endDate": "2026-05-04",
                      "bays": [],
                      "newTasks": []
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Validation failed"));
  }
}
