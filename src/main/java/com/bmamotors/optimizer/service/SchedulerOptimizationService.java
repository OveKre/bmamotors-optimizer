package com.bmamotors.optimizer.service;

import com.bmamotors.optimizer.domain.ConstraintViolationDetail;
import com.bmamotors.optimizer.domain.ExistingBooking;
import com.bmamotors.optimizer.domain.OptimizationMetrics;
import com.bmamotors.optimizer.domain.OptimizationRequest;
import com.bmamotors.optimizer.domain.OptimizationResult;
import com.bmamotors.optimizer.domain.RejectedTask;
import com.bmamotors.optimizer.domain.RepairBayResource;
import com.bmamotors.optimizer.domain.ScheduledAssignment;
import com.bmamotors.optimizer.domain.ServiceTask;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SchedulerOptimizationService {

  private static final double REJECTION_PENALTY_FACTOR = 250.0;
  private static final int PREFERRED_DATE_BONUS = 35;
  private static final int ADJACENCY_BONUS = 20;
  private static final int FRAGMENTATION_PENALTY_FACTOR = 3;
  private static final int SCARCE_LIFT_PENALTY = 30;

  public OptimizationResult optimize(OptimizationRequest request) {
    long startedAt = System.nanoTime();

    validateRequest(request);

    List<LocalDate> workingDates = buildWorkingDates(request);
    int slotsPerDay = calculateSlotsPerDay(request);
    OccupancyCalendar calendar = new OccupancyCalendar(request.bays(), workingDates, slotsPerDay);

    seedExistingBookings(calendar, request, slotsPerDay);

    List<TaskContext> taskContexts =
        request.newTasks().stream()
            .map(task -> toTaskContext(task, request, workingDates, slotsPerDay))
            .toList();

    Map<String, List<CandidateAssignment>> candidatesByTask = new LinkedHashMap<>();
    for (TaskContext taskContext : taskContexts) {
      candidatesByTask.put(
          taskContext.task().taskId(),
          generateCandidates(taskContext, request, workingDates, slotsPerDay));
    }

    List<TaskContext> orderedTasks =
        taskContexts.stream()
            .sorted(
                Comparator.comparingInt(
                        (TaskContext task) -> candidatesByTask.get(task.task().taskId()).size())
                    .thenComparing(
                        (TaskContext task) -> task.task().priority(), Comparator.reverseOrder())
                    .thenComparing(
                        (TaskContext task) -> task.serviceSlots(), Comparator.reverseOrder())
                    .thenComparing(task -> task.task().taskId()))
            .toList();

    SearchStats stats = new SearchStats();
    SearchOutcome best =
        search(
            orderedTasks,
            0,
            calendar,
            candidatesByTask,
            new ArrayList<>(),
            new ArrayList<>(),
            0,
            0.0,
            SearchOutcome.worst(),
            stats,
            request,
            slotsPerDay);

    long runtimeMillis = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
    OptimizationMetrics metrics =
        buildMetrics(
            best,
            calendar,
            workingDates.size(),
            slotsPerDay,
            request.slotMinutes(),
            runtimeMillis,
            stats);
    return new OptimizationResult(best.assignments(), best.rejectedTasks(), metrics);
  }

  private void validateRequest(OptimizationRequest request) {
    if (request.endDate().isBefore(request.startDate())) {
      throw new IllegalArgumentException("endDate must be on or after startDate");
    }

    if (!request.workingDayEnd().isAfter(request.workingDayStart())) {
      throw new IllegalArgumentException("workingDayEnd must be after workingDayStart");
    }

    long dayMinutes =
        Duration.between(request.workingDayStart(), request.workingDayEnd()).toMinutes();
    if (dayMinutes % request.slotMinutes() != 0) {
      throw new IllegalArgumentException("Working day length must be divisible by slotMinutes");
    }

    Set<String> bayIds =
        request.bays().stream().map(RepairBayResource::bayId).collect(Collectors.toSet());
    if (bayIds.size() != request.bays().size()) {
      throw new IllegalArgumentException("Bay IDs must be unique");
    }

    for (ExistingBooking booking : request.existingBookings()) {
      if (!bayIds.contains(booking.bayId())) {
        throw new IllegalArgumentException(
            "Existing booking references unknown bay: " + booking.bayId());
      }
    }

    for (ServiceTask task : request.newTasks()) {
      if (task.latestDate() != null
          && task.earliestDate() != null
          && task.latestDate().isBefore(task.earliestDate())) {
        throw new IllegalArgumentException(
            "Task " + task.taskId() + " has latestDate before earliestDate");
      }

      if (task.latestEndTime() != null
          && task.earliestStartTime() != null
          && !task.latestEndTime().isAfter(task.earliestStartTime())) {
        throw new IllegalArgumentException(
            "Task " + task.taskId() + " has latestEndTime before earliestStartTime");
      }
    }
  }

  private List<LocalDate> buildWorkingDates(OptimizationRequest request) {
    List<LocalDate> dates = new ArrayList<>();
    LocalDate current = request.startDate();
    while (!current.isAfter(request.endDate())) {
      if (!request.blockedDates().contains(current)) {
        dates.add(current);
      }
      current = current.plusDays(1);
    }

    if (dates.isEmpty()) {
      throw new IllegalArgumentException("Scheduling horizon contains no working dates");
    }

    return dates;
  }

  private int calculateSlotsPerDay(OptimizationRequest request) {
    long workingMinutes =
        Duration.between(request.workingDayStart(), request.workingDayEnd()).toMinutes();
    return (int) (workingMinutes / request.slotMinutes());
  }

  private void seedExistingBookings(
      OccupancyCalendar calendar, OptimizationRequest request, int slotsPerDay) {
    for (ExistingBooking booking : request.existingBookings()) {
      int startSlot =
          toSlotCeiling(booking.startTime(), request.workingDayStart(), request.slotMinutes());
      int serviceSlots = ceilToSlots(booking.durationMinutes(), request.slotMinutes());
      int bufferSlots = ceilToSlots(booking.bufferMinutes(), request.slotMinutes());

      if (startSlot < 0 || startSlot + serviceSlots > slotsPerDay) {
        throw new IllegalArgumentException(
            "Existing booking " + booking.bookingId() + " does not fit working day");
      }

      CandidateAssignment assignment =
          new CandidateAssignment(
              booking.bookingId(),
              booking.bayId(),
              booking.date(),
              startSlot,
              serviceSlots,
              bufferSlots,
              List.of("seed-existing-booking"));

      if (!calendar.canReserve(assignment)) {
        throw new IllegalArgumentException("Existing bookings overlap on bay " + booking.bayId());
      }

      calendar.reserve(assignment);
    }
  }

  private TaskContext toTaskContext(
      ServiceTask task,
      OptimizationRequest request,
      List<LocalDate> workingDates,
      int slotsPerDay) {
    int serviceSlots = ceilToSlots(task.durationMinutes(), request.slotMinutes());
    int bufferSlots = ceilToSlots(request.bufferMinutes(), request.slotMinutes());
    if (serviceSlots > slotsPerDay) {
      throw new IllegalArgumentException("Task " + task.taskId() + " exceeds working day capacity");
    }

    LocalDate earliestDate =
        task.earliestDate() == null ? workingDates.getFirst() : task.earliestDate();
    LocalDate latestDate = task.latestDate() == null ? workingDates.getLast() : task.latestDate();

    return new TaskContext(task, serviceSlots, bufferSlots, earliestDate, latestDate);
  }

  private List<CandidateAssignment> generateCandidates(
      TaskContext taskContext,
      OptimizationRequest request,
      List<LocalDate> workingDates,
      int slotsPerDay) {
    List<CandidateAssignment> candidates = new ArrayList<>();
    for (LocalDate date : workingDates) {
      if (date.isBefore(taskContext.earliestDate()) || date.isAfter(taskContext.latestDate())) {
        continue;
      }

      int earliestSlot = toEarliestStartSlot(taskContext.task(), request);
      int latestSlot =
          toLatestStartSlot(taskContext.task(), request, taskContext.serviceSlots(), slotsPerDay);
      if (latestSlot < earliestSlot) {
        continue;
      }

      for (RepairBayResource bay : request.bays()) {
        if (!bay.active() || !isBayCompatible(bay, taskContext.task())) {
          continue;
        }

        for (int slot = earliestSlot; slot <= latestSlot; slot++) {
          if (slot + taskContext.serviceSlots() > slotsPerDay) {
            continue;
          }

          List<String> heuristics = new ArrayList<>();
          heuristics.add("most-constrained-first");
          heuristics.add("forward-checking");
          if (Objects.equals(taskContext.task().preferredDate(), date)) {
            heuristics.add("preferred-date");
          }

          candidates.add(
              new CandidateAssignment(
                  taskContext.task().taskId(),
                  bay.bayId(),
                  date,
                  slot,
                  taskContext.serviceSlots(),
                  taskContext.bufferSlots(),
                  List.copyOf(heuristics)));
        }
      }
    }

    return candidates;
  }

  private boolean isBayCompatible(RepairBayResource bay, ServiceTask task) {
    boolean liftConstraint = !task.requiresLift() || bay.hasLift();
    boolean capabilityConstraint = bay.capabilities().containsAll(task.requiredCapabilities());
    return liftConstraint && capabilityConstraint;
  }

  private int toEarliestStartSlot(ServiceTask task, OptimizationRequest request) {
    if (task.earliestStartTime() == null) {
      return 0;
    }

    return Math.max(
        0,
        toSlotCeiling(task.earliestStartTime(), request.workingDayStart(), request.slotMinutes()));
  }

  private int toLatestStartSlot(
      ServiceTask task, OptimizationRequest request, int serviceSlots, int slotsPerDay) {
    if (task.latestEndTime() == null) {
      return slotsPerDay - serviceSlots;
    }

    long latestStartMinuteOffset =
        Duration.between(request.workingDayStart(), task.latestEndTime()).toMinutes()
            - (long) task.durationMinutes();
    if (latestStartMinuteOffset < 0) {
      return -1;
    }

    int latestSlot = (int) Math.floor(latestStartMinuteOffset / (double) request.slotMinutes());
    return Math.min(latestSlot, slotsPerDay - serviceSlots);
  }

  private SearchOutcome search(
      List<TaskContext> orderedTasks,
      int index,
      OccupancyCalendar calendar,
      Map<String, List<CandidateAssignment>> candidatesByTask,
      List<ScheduledAssignment> currentAssignments,
      List<RejectedTask> currentRejectedTasks,
      int scheduledPriority,
      double accumulatedScore,
      SearchOutcome bestSoFar,
      SearchStats stats,
      OptimizationRequest request,
      int slotsPerDay) {
    stats.exploredNodes++;
    if (stats.exploredNodes > request.searchNodeLimit()) {
      stats.nodeLimitReached = true;
      return bestSoFar;
    }

    int remainingTasks = orderedTasks.size() - index;
    if (currentAssignments.size() + remainingTasks < bestSoFar.scheduledCount()) {
      return bestSoFar;
    }

    if (index == orderedTasks.size()) {
      SearchOutcome candidate =
          new SearchOutcome(
              List.copyOf(currentAssignments),
              List.copyOf(currentRejectedTasks),
              currentAssignments.size(),
              scheduledPriority,
              accumulatedScore);
      return betterOf(bestSoFar, candidate);
    }

    TaskContext taskContext = orderedTasks.get(index);
    List<CandidateAssignment> viableCandidates =
        candidatesByTask.get(taskContext.task().taskId()).stream()
            .filter(calendar::canReserve)
            .sorted(
                Comparator.comparingDouble(
                        (CandidateAssignment candidate) ->
                            evaluateCandidateScore(
                                taskContext, candidate, calendar, request, slotsPerDay))
                    .reversed()
                    .thenComparing(CandidateAssignment::date)
                    .thenComparingInt(CandidateAssignment::startSlot)
                    .thenComparing(CandidateAssignment::bayId))
            .toList();

    SearchOutcome bestLocal = bestSoFar;
    for (CandidateAssignment candidate : viableCandidates) {
      stats.evaluatedPlacements++;
      double candidateScore =
          evaluateCandidateScore(taskContext, candidate, calendar, request, slotsPerDay);
      calendar.reserve(candidate);
      currentAssignments.add(
          toScheduledAssignment(taskContext, candidate, request, candidateScore));

      bestLocal =
          search(
              orderedTasks,
              index + 1,
              calendar,
              candidatesByTask,
              currentAssignments,
              currentRejectedTasks,
              scheduledPriority + taskContext.task().priority(),
              accumulatedScore + candidateScore,
              bestLocal,
              stats,
              request,
              slotsPerDay);

      currentAssignments.removeLast();
      calendar.release(candidate);
    }

    currentRejectedTasks.add(rejectedTask(taskContext));
    bestLocal =
        search(
            orderedTasks,
            index + 1,
            calendar,
            candidatesByTask,
            currentAssignments,
            currentRejectedTasks,
            scheduledPriority,
            accumulatedScore - rejectionPenalty(taskContext),
            bestLocal,
            stats,
            request,
            slotsPerDay);
    currentRejectedTasks.removeLast();
    stats.backtrackCount++;
    return bestLocal;
  }

  private ScheduledAssignment toScheduledAssignment(
      TaskContext taskContext,
      CandidateAssignment candidate,
      OptimizationRequest request,
      double scoreContribution) {
    LocalTime startTime =
        request.workingDayStart().plusMinutes((long) candidate.startSlot() * request.slotMinutes());
    LocalTime endTime =
        startTime.plusMinutes((long) candidate.serviceSlots() * request.slotMinutes());
    LocalTime reservedUntil =
        startTime.plusMinutes(
            (long) (candidate.serviceSlots() + candidate.bufferSlots()) * request.slotMinutes());

    return new ScheduledAssignment(
        taskContext.task().taskId(),
        taskContext.task().title(),
        taskContext.task().priority(),
        candidate.bayId(),
        candidate.date(),
        startTime,
        endTime,
        reservedUntil,
        candidate.heuristics(),
        round(scoreContribution));
  }

  private RejectedTask rejectedTask(TaskContext taskContext) {
    return new RejectedTask(
        taskContext.task().taskId(),
        taskContext.task().title(),
        taskContext.task().priority(),
        List.of(
            new ConstraintViolationDetail(
                "NO_FEASIBLE_SLOT",
                "No feasible placement remained after applying resource, time, and overlap constraints")));
  }

  private double evaluateCandidateScore(
      TaskContext taskContext,
      CandidateAssignment candidate,
      OccupancyCalendar calendar,
      OptimizationRequest request,
      int slotsPerDay) {
    int dayOffset =
        (int)
            Duration.between(request.startDate().atStartOfDay(), candidate.date().atStartOfDay())
                .toDays();
    int priorityScore = taskContext.task().priority() * 100;
    int earlyStartScore = Math.max(0, slotsPerDay - candidate.startSlot());
    int preferredDateBonus =
        Objects.equals(taskContext.task().preferredDate(), candidate.date())
            ? PREFERRED_DATE_BONUS
            : 0;
    int adjacencyBonus = calendar.hasAdjacentReservation(candidate) ? ADJACENCY_BONUS : 0;
    int scarceLiftPenalty =
        usesScarceLiftCapacity(taskContext.task(), candidate, request) ? SCARCE_LIFT_PENALTY : 0;
    int leftGap =
        calendar.freeSlotsBefore(candidate.date(), candidate.bayId(), candidate.startSlot());
    int rightGap =
        calendar.freeSlotsAfter(
            candidate.date(),
            candidate.bayId(),
            candidate.startSlot() + candidate.totalReservedSlots() - 1);
    int fragmentationPenalty = Math.min(leftGap, rightGap) * FRAGMENTATION_PENALTY_FACTOR;
    return priorityScore
        + earlyStartScore
        + preferredDateBonus
        + adjacencyBonus
        - (dayOffset * 12.0)
        - fragmentationPenalty
        - scarceLiftPenalty;
  }

  private double rejectionPenalty(TaskContext taskContext) {
    return taskContext.task().priority() * REJECTION_PENALTY_FACTOR;
  }

  private boolean usesScarceLiftCapacity(
      ServiceTask task, CandidateAssignment candidate, OptimizationRequest request) {
    if (task.requiresLift()) {
      return false;
    }

    return request.bays().stream()
        .filter(bay -> bay.bayId().equals(candidate.bayId()))
        .findFirst()
        .map(RepairBayResource::hasLift)
        .orElse(false);
  }

  private SearchOutcome betterOf(SearchOutcome first, SearchOutcome second) {
    if (first.scheduledCount() != second.scheduledCount()) {
      return first.scheduledCount() > second.scheduledCount() ? first : second;
    }

    if (first.scheduledPriority() != second.scheduledPriority()) {
      return first.scheduledPriority() > second.scheduledPriority() ? first : second;
    }

    if (Double.compare(first.score(), second.score()) != 0) {
      return Double.compare(first.score(), second.score()) > 0 ? first : second;
    }

    return first.rejectedTasks().size() <= second.rejectedTasks().size() ? first : second;
  }

  private OptimizationMetrics buildMetrics(
      SearchOutcome outcome,
      OccupancyCalendar calendar,
      int workingDayCount,
      int slotsPerDay,
      int slotMinutes,
      long runtimeMillis,
      SearchStats stats) {
    double occupancyRate =
        calculateOccupancyRate(
            outcome.assignments(),
            workingDayCount,
            calendar.activeBayCount(),
            slotsPerDay,
            slotMinutes);
    double averageGapMinutes = calculateAverageGapMinutes(outcome.assignments());
    return new OptimizationMetrics(
        outcome.assignments().size(),
        outcome.rejectedTasks().size(),
        outcome.assignments().size() + outcome.rejectedTasks().size(),
        round(occupancyRate),
        round(averageGapMinutes),
        stats.evaluatedPlacements,
        stats.backtrackCount,
        stats.exploredNodes,
        runtimeMillis,
        stats.nodeLimitReached,
        round(outcome.score()));
  }

  private double calculateOccupancyRate(
      List<ScheduledAssignment> assignments,
      int workingDayCount,
      int bayCount,
      int slotsPerDay,
      int slotMinutes) {
    if (workingDayCount <= 0 || bayCount <= 0 || slotsPerDay <= 0) {
      return 0.0;
    }

    long usedMinutes =
        assignments.stream()
            .mapToLong(
                assignment ->
                    Duration.between(assignment.startTime(), assignment.endTime()).toMinutes())
            .sum();
    long totalMinutes = (long) workingDayCount * bayCount * slotsPerDay * slotMinutes;
    return totalMinutes == 0 ? 0.0 : (usedMinutes * 100.0) / totalMinutes;
  }

  private double calculateAverageGapMinutes(List<ScheduledAssignment> assignments) {
    Map<String, List<ScheduledAssignment>> groupedAssignments =
        assignments.stream()
            .collect(
                Collectors.groupingBy(
                    assignment -> assignment.date() + "::" + assignment.bayId(),
                    LinkedHashMap::new,
                    Collectors.toList()));

    List<Long> gaps = new ArrayList<>();
    for (List<ScheduledAssignment> bayAssignments : groupedAssignments.values()) {
      List<ScheduledAssignment> sortedAssignments =
          bayAssignments.stream()
              .sorted(Comparator.comparing(ScheduledAssignment::startTime))
              .toList();

      for (int index = 1; index < sortedAssignments.size(); index++) {
        ScheduledAssignment previous = sortedAssignments.get(index - 1);
        ScheduledAssignment current = sortedAssignments.get(index);
        long gapMinutes =
            Duration.between(previous.reservedUntil(), current.startTime()).toMinutes();
        if (gapMinutes > 0) {
          gaps.add(gapMinutes);
        }
      }
    }

    return gaps.isEmpty() ? 0.0 : gaps.stream().mapToLong(Long::longValue).average().orElse(0.0);
  }

  private int ceilToSlots(int durationMinutes, int slotMinutes) {
    return (int) Math.ceil(durationMinutes / (double) slotMinutes);
  }

  private int toSlotCeiling(LocalTime time, LocalTime dayStart, int slotMinutes) {
    long minuteOffset = Duration.between(dayStart, time).toMinutes();
    return (int) Math.ceil(minuteOffset / (double) slotMinutes);
  }

  private double round(double value) {
    return Math.round(value * 100.0) / 100.0;
  }

  private record TaskContext(
      ServiceTask task,
      int serviceSlots,
      int bufferSlots,
      LocalDate earliestDate,
      LocalDate latestDate) {}

  private record CandidateAssignment(
      String taskId,
      String bayId,
      LocalDate date,
      int startSlot,
      int serviceSlots,
      int bufferSlots,
      List<String> heuristics) {

    private int totalReservedSlots() {
      return serviceSlots + bufferSlots;
    }
  }

  private record SearchOutcome(
      List<ScheduledAssignment> assignments,
      List<RejectedTask> rejectedTasks,
      int scheduledCount,
      int scheduledPriority,
      double score) {

    private static SearchOutcome worst() {
      return new SearchOutcome(List.of(), List.of(), -1, -1, Double.NEGATIVE_INFINITY);
    }
  }

  private static final class SearchStats {
    private long evaluatedPlacements;
    private long backtrackCount;
    private long exploredNodes;
    private boolean nodeLimitReached;
  }

  private static final class OccupancyCalendar {
    private final Map<LocalDate, Map<String, boolean[]>> occupancy = new HashMap<>();
    private final int slotsPerDay;
    private final int activeBayCount;

    private OccupancyCalendar(
        List<RepairBayResource> bays, Collection<LocalDate> dates, int slotsPerDay) {
      this.slotsPerDay = slotsPerDay;
      this.activeBayCount = (int) bays.stream().filter(RepairBayResource::active).count();

      for (LocalDate date : dates) {
        Map<String, boolean[]> baySlots = new LinkedHashMap<>();
        for (RepairBayResource bay : bays) {
          if (bay.active()) {
            baySlots.put(bay.bayId(), new boolean[slotsPerDay]);
          }
        }
        occupancy.put(date, baySlots);
      }
    }

    private boolean canReserve(CandidateAssignment assignment) {
      Map<String, boolean[]> baySlots = occupancy.get(assignment.date());
      if (baySlots == null || !baySlots.containsKey(assignment.bayId())) {
        return false;
      }

      if (assignment.startSlot() < 0
          || assignment.startSlot() + assignment.serviceSlots() > slotsPerDay) {
        return false;
      }

      boolean[] slots = baySlots.get(assignment.bayId());
      for (int offset = 0; offset < assignment.totalReservedSlots(); offset++) {
        int slotIndex = assignment.startSlot() + offset;
        if (slotIndex >= slotsPerDay) {
          break;
        }
        if (slots[slotIndex]) {
          return false;
        }
      }
      return true;
    }

    private void reserve(CandidateAssignment assignment) {
      boolean[] slots = occupancy.get(assignment.date()).get(assignment.bayId());
      for (int offset = 0; offset < assignment.totalReservedSlots(); offset++) {
        int slotIndex = assignment.startSlot() + offset;
        if (slotIndex >= slotsPerDay) {
          break;
        }
        slots[slotIndex] = true;
      }
    }

    private void release(CandidateAssignment assignment) {
      boolean[] slots = occupancy.get(assignment.date()).get(assignment.bayId());
      for (int offset = 0; offset < assignment.totalReservedSlots(); offset++) {
        int slotIndex = assignment.startSlot() + offset;
        if (slotIndex >= slotsPerDay) {
          break;
        }
        slots[slotIndex] = false;
      }
    }

    private boolean hasAdjacentReservation(CandidateAssignment assignment) {
      boolean[] slots = occupancy.get(assignment.date()).get(assignment.bayId());
      int previousIndex = assignment.startSlot() - 1;
      int nextIndex = assignment.startSlot() + assignment.totalReservedSlots();
      return (previousIndex >= 0 && slots[previousIndex])
          || (nextIndex < slotsPerDay && slots[nextIndex]);
    }

    private int freeSlotsBefore(LocalDate date, String bayId, int startSlot) {
      boolean[] slots = occupancy.get(date).get(bayId);
      int freeSlots = 0;
      for (int index = startSlot - 1; index >= 0 && !slots[index]; index--) {
        freeSlots++;
      }
      return freeSlots;
    }

    private int freeSlotsAfter(LocalDate date, String bayId, int endSlotInclusive) {
      boolean[] slots = occupancy.get(date).get(bayId);
      int freeSlots = 0;
      for (int index = endSlotInclusive + 1; index < slotsPerDay && !slots[index]; index++) {
        freeSlots++;
      }
      return freeSlots;
    }

    private int activeBayCount() {
      return activeBayCount;
    }
  }
}
