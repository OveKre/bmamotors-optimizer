# Existing System Context

## Why this file exists

The coursework explicitly asks for an explanation when the work is an extension or extraction of an existing system. This document provides that explanation for the BMA Motors optimizer.

## Source system

The source business domain comes from the `bmamotors` project, a workshop management and customer-service application. The Java project in this repository does not replace that system. Instead, it extracts and reformulates the hardest scheduling problem from that domain into a standalone Spring Boot optimizer.

## What was reused conceptually

The Java optimizer reuses the problem model, not the original PHP code.

The following concepts were carried over:

- repair bays as scarce resources
- lift vs non-lift compatibility
- service durations and buffer times
- booking day and start time constraints
- multi-service combined duration
- workstation board scheduling rules
- next-available and calendar-availability behavior

## Source evidence from the predecessor repository

The source-system link is supported by the following `bmamotors` commits and artifacts:

- `c72e54a` — bay-based booking system with service-aware scheduling
- `7b0606a` — configured lift and non-lift bay layout
- `5ee975b` and `79d0e3b` — duration override and persisted resize behavior
- `2570ed7` — multi-service booking support with combined duration impact
- `449d6fa` — drag & drop workstation booking management
- `34800e8` — workstation board redesign
- `538bf70` — confirmed booking sync and work-order schedule defaults
- `b3bee43`, `dfbf53c`, `db2efe9`, `2f8abf6` — booking availability and admin schedule hardening
- `5ea447d` — booking time storage hardening

Relevant domain model fields visible in the predecessor repository:

- `repair_bays.has_lift`
- `services.base_duration_minutes`
- `services.buffer_minutes`
- `services.duration_minutes`
- `services.requires_lift`
- `bookings.repair_bay_id`
- `bookings.booking_date`
- `bookings.booking_time`

## Compatibility boundary

This Java service is compatible at the data-contract level. It expects JSON that can be produced from the original BMA Motors booking domain. That means an integration layer could later transform Laravel-side records into:

- active bays
- existing bookings
- candidate service tasks
- blocked dates and working-day settings

The integration point is HTTP:

- `POST /api/v1/schedule/optimize`

## Why a separate Java service was created

The coursework goal is not only to have working business logic, but to demonstrate:

- algorithmic complexity
- correctness reasoning
- Big-O analysis
- benchmarked performance
- technology-appropriate code quality enforcement

Those goals are easier to demonstrate clearly in a focused Spring Boot module than inside the broader `bmamotors` application.
