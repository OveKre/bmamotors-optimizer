# BMA Motors Optimizer

`bmamotors-optimizer` is a Java Spring Boot scheduling optimizer for the BMA Motors workshop domain. It focuses on the algorithmically complex part of workshop planning: deciding which jobs should be placed into which bays, on which day, and at what start time while respecting real operational constraints.

## Problem

The workshop already has business rules around repair bays, service durations, lift requirements, buffers, and booking conflicts. The missing piece is an optimization module that can evaluate multiple feasible placements and select a higher-quality schedule than a simple first-fit or CRUD-style placement routine.

This project solves that by exposing a REST API that:

- accepts workshop capacity, existing bookings, and new service requests
- applies hard constraints such as lift compatibility, time windows, overlap prevention, and capability matching
- uses CSP-style search with heuristics to maximize scheduled work and reduce wasted time
- returns a full placement proposal plus rejected tasks and optimization metrics

## Relation to the Existing System

This project is a Java port of the algorithmic scheduling problem from the existing `bmamotors` workshop application. The original system is a production-style Laravel application for bookings, work orders, workstations, and customer operations. The Java module isolates the planning and optimization problem into a dedicated Spring Boot service so that the complex scheduling logic can be reasoned about, tested, benchmarked, and later integrated over HTTP.

The compatibility target is the BMA Motors booking domain:

- `repair_bays.has_lift` and active bay configuration
- `services.base_duration_minutes`, `services.buffer_minutes`, `services.duration_minutes`, and `services.requires_lift`
- `bookings.repair_bay_id`, `bookings.booking_date`, and `bookings.booking_time`
- combined-duration behavior from multi-service bookings
- admin workstation scheduling and availability rules

The detailed source-system mapping is documented in [EXISTING_SYSTEM_CONTEXT.md](EXISTING_SYSTEM_CONTEXT.md).

## Measurable Goals

- always return only constraint-safe schedules
- maximize the number of scheduled tasks before rejecting work
- preserve scarce lift capacity for lift-required tasks
- keep runtime fast enough for admin-side decision support
- expose measurable search and schedule-quality metrics

## Stack

- Java 21
- Spring Boot 3
- Maven
- JUnit 5 and Spring Boot Test
- Spotless + Checkstyle
- JaCoCo
- GitHub Actions

## Public API

`POST /api/v1/schedule/optimize`

Example request: [src/main/resources/examples/optimize-request.json](src/main/resources/examples/optimize-request.json)

Example response shape:

```json
{
  "assignments": [
    {
      "taskId": "task-001",
      "bayId": "bay-1",
      "date": "2026-05-04",
      "startTime": "10:00:00",
      "endTime": "11:00:00",
      "reservedUntil": "11:30:00",
      "appliedHeuristics": ["most-constrained-first", "forward-checking"]
    }
  ],
  "rejectedTasks": [],
  "metrics": {
    "scheduledCount": 1,
    "rejectedCount": 0,
    "totalTasks": 1,
    "occupancyRate": 12.5,
    "averageGapMinutes": 0.0,
    "evaluatedPlacements": 6,
    "backtrackCount": 1,
    "runtimeMillis": 5,
    "score": 143.0
  }
}
```

## Core Constraints

- bay must be active
- lift-required work can only use lift bays
- bay capabilities must cover task capabilities
- service duration must fit inside the working day
- reserved slots must not overlap existing or new assignments
- task date and time windows must be respected
- blocked dates are excluded from the scheduling horizon

## Heuristics

- most constrained first: tasks with fewer candidate placements are scheduled first
- higher priority first: urgent work is preferred when candidate counts are equal
- longer duration first: long jobs are scheduled before short jobs when otherwise tied
- forward checking: every branch checks live occupancy before placing a task
- adjacency bonus: candidates touching existing work get a better score to reduce fragmentation

## Local Commands

```bash
mvn test
mvn verify
mvn spotless:apply
mvn checkstyle:check
mvn -q exec:java -Dexec.mainClass=com.bmamotors.optimizer.benchmark.OptimizerBenchmarkRunner
```

If `exec-maven-plugin` is not configured in your IDE workflow, run the benchmark runner directly from the IDE or package the project first and execute the main class.

## Project Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md)
- [EXISTING_SYSTEM_CONTEXT.md](EXISTING_SYSTEM_CONTEXT.md)
- [TESTS.md](TESTS.md)
- [PERFORMANCE.md](PERFORMANCE.md)
- [TECHNICAL_MEMO.md](TECHNICAL_MEMO.md)
- [DEMO.md](DEMO.md)
- [WORKLOG.md](WORKLOG.md)
