# Demo Script

This file is a ready-made script for the required `<= 3 min` demo video or GIF.

## Demo goal

Show that the project is:

- buildable and runnable
- connected to a real business problem
- algorithmically non-trivial
- measurable through output metrics

## Recommended recording flow

### 1. Opening context — 20 to 30 seconds

- open the project root
- show `README.md`
- say:
  “This is a Java Spring Boot scheduling optimizer for the BMA Motors workshop domain. It solves the hard part of planning: which job goes to which bay, on which day and time, under lift, duration, buffer, and overlap constraints.”

### 2. Build proof — 15 to 20 seconds

Run:

```bash
mvn verify
```

Say:
“Build, style checks, tests, and JaCoCo coverage all run in one command.”

### 3. UI and API demonstration — 60 to 80 seconds

- open `http://localhost:8080`
- show the landing page
- keep the example JSON in the request editor
- click `Run Optimizer`
- show the returned assignments, rejected tasks if any, and metrics

Say:
“The UI is a thin browser shell over the Spring API. The actual scheduling engine runs on the backend and returns a structured optimization result.”

### 4. Algorithm explanation — 35 to 45 seconds

Open:

- `ARCHITECTURE.md`
- `SchedulerOptimizationService.java`

Say:
“The optimizer uses CSP-style search with heuristics. It generates feasible candidates, orders tasks by the most constrained first rule, applies forward checking, and uses a score that prefers early placements, preferred dates, and preservation of scarce lift capacity.”

### 5. Performance evidence — 20 to 30 seconds

Open `PERFORMANCE.md` and highlight the benchmark table.

Say:
“The module was benchmarked on deterministic small, medium, and large scenarios. The measured runtime and explored placements are documented here.”

### 6. Existing-system linkage — 15 to 20 seconds

Open `EXISTING_SYSTEM_CONTEXT.md`.

Say:
“This is not a fictional domain. The optimizer was extracted from the existing BMA Motors booking and workstation problem and reformulated as a standalone Java service.”

## Minimum files to show during recording

- `README.md`
- browser at `http://localhost:8080`
- `ARCHITECTURE.md`
- `PERFORMANCE.md`
- `EXISTING_SYSTEM_CONTEXT.md`

## Final recording checklist

- the app is already running before recording starts
- browser page loads without 404
- one successful optimization request is shown
- benchmark table is visible
- file names are readable on screen
- total length stays under 3 minutes
