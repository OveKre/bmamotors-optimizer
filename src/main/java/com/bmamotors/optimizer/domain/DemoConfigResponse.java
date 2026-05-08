package com.bmamotors.optimizer.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record DemoConfigResponse(
    LocalTime workingDayStart,
    LocalTime workingDayEnd,
    int slotMinutes,
    int bufferMinutes,
    Set<LocalDate> blockedDates,
    List<RepairBayResource> bays,
    List<ExistingBooking> existingBookings,
    List<ServiceTemplate> serviceTemplates) {

  public DemoConfigResponse {
    blockedDates = blockedDates == null ? Set.of() : Set.copyOf(blockedDates);
    bays = bays == null ? List.of() : List.copyOf(bays);
    existingBookings = existingBookings == null ? List.of() : List.copyOf(existingBookings);
    serviceTemplates = serviceTemplates == null ? List.of() : List.copyOf(serviceTemplates);
  }
}
