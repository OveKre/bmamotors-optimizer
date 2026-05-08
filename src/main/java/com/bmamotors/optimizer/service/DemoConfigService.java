package com.bmamotors.optimizer.service;

import com.bmamotors.optimizer.domain.DemoConfigResponse;
import com.bmamotors.optimizer.domain.ExistingBooking;
import com.bmamotors.optimizer.domain.RepairBayResource;
import com.bmamotors.optimizer.domain.ServiceTemplate;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class DemoConfigService {

  public DemoConfigResponse getDemoConfig() {
    return new DemoConfigResponse(
        LocalTime.of(9, 0),
        LocalTime.of(18, 0),
        30,
        15,
        Set.of(LocalDate.of(2026, 5, 10)),
        List.of(
            new RepairBayResource(
                "bay-1", "Lift Bay 1", true, Set.of("DIAGNOSTICS", "BRAKES"), true),
            new RepairBayResource("bay-2", "Lift Bay 2", true, Set.of("DIAGNOSTICS"), true),
            new RepairBayResource("bay-3", "General Bay 3", false, Set.of("DIAGNOSTICS"), true)),
        List.of(
            new ExistingBooking(
                "booking-001", "bay-1", LocalDate.of(2026, 5, 4), LocalTime.of(9, 0), 90, 15),
            new ExistingBooking(
                "booking-002", "bay-2", LocalDate.of(2026, 5, 4), LocalTime.of(11, 0), 60, 15),
            new ExistingBooking(
                "booking-003", "bay-3", LocalDate.of(2026, 5, 5), LocalTime.of(10, 0), 30, 15)),
        List.of(
            new ServiceTemplate(
                "brake-inspection", "Brake inspection", 60, true, Set.of("BRAKES"), 10),
            new ServiceTemplate("diagnostics", "Diagnostics", 30, false, Set.of("DIAGNOSTICS"), 6),
            new ServiceTemplate("oil-service", "Oil service", 45, false, Set.of("DIAGNOSTICS"), 5),
            new ServiceTemplate(
                "suspension-check", "Suspension check", 90, true, Set.of("DIAGNOSTICS"), 8)));
  }
}
