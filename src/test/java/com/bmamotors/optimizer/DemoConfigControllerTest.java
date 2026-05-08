package com.bmamotors.optimizer;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bmamotors.optimizer.api.DemoConfigController;
import com.bmamotors.optimizer.domain.DemoConfigResponse;
import com.bmamotors.optimizer.domain.ExistingBooking;
import com.bmamotors.optimizer.domain.RepairBayResource;
import com.bmamotors.optimizer.domain.ServiceTemplate;
import com.bmamotors.optimizer.service.DemoConfigService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DemoConfigController.class)
class DemoConfigControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private DemoConfigService demoConfigService;

  @Test
  void returnsDemoWorkshopConfiguration() throws Exception {
    DemoConfigResponse response =
        new DemoConfigResponse(
            LocalTime.of(9, 0),
            LocalTime.of(18, 0),
            30,
            15,
            Set.of(LocalDate.of(2026, 5, 10)),
            List.of(
                new RepairBayResource(
                    "bay-1", "Lift Bay 1", true, Set.of("DIAGNOSTICS", "BRAKES"), true)),
            List.of(
                new ExistingBooking(
                    "booking-001", "bay-1", LocalDate.of(2026, 5, 4), LocalTime.of(9, 0), 90, 15)),
            List.of(
                new ServiceTemplate(
                    "brake-inspection", "Brake inspection", 60, true, Set.of("BRAKES"), 10)));

    when(demoConfigService.getDemoConfig()).thenReturn(response);

    mockMvc
        .perform(get("/api/v1/demo/config"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slotMinutes").value(30))
        .andExpect(jsonPath("$.bays[0].bayId").value("bay-1"))
        .andExpect(jsonPath("$.serviceTemplates[0].id").value("brake-inspection"));
  }
}
