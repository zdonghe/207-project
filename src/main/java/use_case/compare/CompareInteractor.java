package use_case.compare;

import entity.Building;
import entity.Evaluation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Retrieves two buildings and calculates their evaluation and ward comparisons. */
public final class CompareInteractor implements CompareInputBoundary {
  private static final int MINIMUM_WARD_PEERS = 3;

  private final EvaluationRepository evaluationRepository;
  private final CompareOutputBoundary outputBoundary;

  /** Creates the comparison interactor. */
  public CompareInteractor(
      EvaluationRepository evaluationRepository,
      CompareOutputBoundary outputBoundary) {
    this.evaluationRepository = evaluationRepository;
    this.outputBoundary = outputBoundary;
  }

  @Override
  public void execute(CompareInputData inputData) {
    if (inputData == null
        || inputData.getFirstRsn().isBlank()
        || inputData.getSecondRsn().isBlank()) {
      outputBoundary.presentError("Select two buildings before comparing.");
      return;
    }
    String firstRsn = inputData.getFirstRsn();
    String secondRsn = inputData.getSecondRsn();
    if (firstRsn.equalsIgnoreCase(secondRsn)) {
      outputBoundary.presentError("Choose two different buildings to compare.");
      return;
    }

    final BuildingLookupResult firstLookup;
    final BuildingLookupResult secondLookup;
    try {
      firstLookup = evaluationRepository.findByRsn(firstRsn);
      secondLookup = evaluationRepository.findByRsn(secondRsn);
    } catch (EvaluationDataAccessException ex) {
      outputBoundary.presentError(
          "Could not retrieve the selected buildings. Check the data source and try again.");
      return;
    }

    Building first = findExactBuilding(firstLookup, firstRsn);
    Building second = findExactBuilding(secondLookup, secondRsn);
    if (first == null || second == null) {
      outputBoundary.presentError(missingBuildingMessage(first == null, second == null));
      return;
    }

    DataStatus status = new DataStatus(firstLookup, secondLookup);
    Map<String, BuildingLookupResult> wardResults = new LinkedHashMap<>();
    CompareBuildingData firstData = createBuildingData(first, wardResults, status);
    CompareBuildingData secondData = createBuildingData(second, wardResults, status);
    List<EvaluationComparisonRow> rows = alignEvaluations(first, second);
    boolean yearMismatch = rows.stream().anyMatch(EvaluationComparisonRow::isYearMismatch);
    String summary = buildSummary(first, second, rows, yearMismatch);
    String message = buildMessage(first, second, yearMismatch, status);

    outputBoundary.present(new CompareOutputData(
        firstData,
        secondData,
        rows,
        status.fromCache,
        status.truncated,
        yearMismatch,
        summary,
        message));
  }

  private CompareBuildingData createBuildingData(
      Building building,
      Map<String, BuildingLookupResult> wardResults,
      DataStatus status) {
    WardBenchmarkData benchmark = calculateWardBenchmark(building, wardResults, status);
    return new CompareBuildingData(building, benchmark);
  }

  private WardBenchmarkData calculateWardBenchmark(
      Building building,
      Map<String, BuildingLookupResult> wardResults,
      DataStatus status) {
    String ward = building.getWard();
    if (ward == null || ward.isBlank()) {
      return unavailableBenchmark(ward, 0, "Ward information is unavailable.");
    }

    BuildingLookupResult wardResult = wardResults.get(ward);
    if (wardResult == null) {
      try {
        wardResult = evaluationRepository.findByWard(ward);
        if (wardResult == null) {
          return unavailableBenchmark(ward, 0, "Ward data could not be loaded.");
        }
        wardResults.put(ward, wardResult);
        status.include(wardResult);
      } catch (EvaluationDataAccessException ex) {
        return unavailableBenchmark(ward, 0, "Ward data could not be loaded.");
      }
    }
    if (wardResult.isTruncated()) {
      return unavailableBenchmark(
          ward, 0, "The ward result is incomplete, so its benchmark is unavailable.");
    }

    List<Integer> peerScores = wardResult.getBuildings().stream()
        .filter(peer -> !peer.getRsn().equalsIgnoreCase(building.getRsn()))
        .map(Building::getLatestEvaluation)
        .filter(java.util.Optional::isPresent)
        .map(java.util.Optional::get)
        .map(Evaluation::getCurrentScore)
        .filter(score -> score != null)
        .collect(Collectors.toList());

    if (peerScores.size() < MINIMUM_WARD_PEERS) {
      return unavailableBenchmark(
          ward,
          peerScores.size(),
          "At least " + MINIMUM_WARD_PEERS + " evaluated peer buildings are required.");
    }

    double average = peerScores.stream().mapToInt(Integer::intValue).average().orElse(0.0);
    Integer latestScore = building.getLatestEvaluation()
        .map(Evaluation::getCurrentScore).orElse(null);
    Double difference = latestScore == null ? null : latestScore - average;
    return new WardBenchmarkData(
        ward, true, average, peerScores.size(), difference,
        "Average current score of evaluated buildings in this ward, excluding this building.");
  }

  private static WardBenchmarkData unavailableBenchmark(
      String ward, int peerCount, String message) {
    return new WardBenchmarkData(ward, false, null, peerCount, null, message);
  }

  private static Building findExactBuilding(BuildingLookupResult result, String rsn) {
    if (result == null) {
      return null;
    }
    return result.getBuildings().stream()
        .filter(building -> building.getRsn().equalsIgnoreCase(rsn))
        .findFirst()
        .orElse(null);
  }

  private static String missingBuildingMessage(boolean firstMissing, boolean secondMissing) {
    if (firstMissing && secondMissing) {
      return "Neither selected building could be found. Return to search and select them again.";
    }
    return firstMissing
        ? "The first selected building could not be found. Return to search and select it again."
        : "The second selected building could not be found. Return to search and select it again.";
  }

  private static List<EvaluationComparisonRow> alignEvaluations(
      Building first, Building second) {
    Map<Integer, Evaluation> firstByYear = evaluationsByYear(first);
    Map<Integer, Evaluation> secondByYear = evaluationsByYear(second);
    List<Integer> commonYears = firstByYear.keySet().stream()
        .filter(secondByYear::containsKey)
        .sorted()
        .collect(Collectors.toList());

    if (!commonYears.isEmpty()) {
      return commonYears.stream()
          .map(year -> createRow(firstByYear.get(year), secondByYear.get(year), false))
          .collect(Collectors.toList());
    }
    if (firstByYear.isEmpty()) {
      return secondByYear.values().stream()
          .map(evaluation -> createOneSidedRow(null, evaluation))
          .collect(Collectors.toList());
    }
    if (secondByYear.isEmpty()) {
      return firstByYear.values().stream()
          .map(evaluation -> createOneSidedRow(evaluation, null))
          .collect(Collectors.toList());
    }

    Evaluation[] closest = findClosestPair(firstByYear, secondByYear);
    return List.of(createRow(closest[0], closest[1], true));
  }

  private static Map<Integer, Evaluation> evaluationsByYear(Building building) {
    Map<Integer, Evaluation> byYear = new TreeMap<>();
    Comparator<Evaluation> completionOrder = Comparator.comparing(
        Evaluation::getCompletedOn, Comparator.nullsFirst(Comparator.naturalOrder()));
    for (Evaluation evaluation : building.getEvaluationHistory()) {
      Evaluation existing = byYear.get(evaluation.getYear());
      if (existing == null || completionOrder.compare(existing, evaluation) <= 0) {
        byYear.put(evaluation.getYear(), evaluation);
      }
    }
    return byYear;
  }

  private static Evaluation[] findClosestPair(
      Map<Integer, Evaluation> firstByYear,
      Map<Integer, Evaluation> secondByYear) {
    Evaluation bestFirst = null;
    Evaluation bestSecond = null;
    int bestDistance = Integer.MAX_VALUE;
    int bestMostRecentYear = Integer.MIN_VALUE;
    for (Evaluation first : firstByYear.values()) {
      for (Evaluation second : secondByYear.values()) {
        int distance = Math.abs(first.getYear() - second.getYear());
        int mostRecentYear = Math.max(first.getYear(), second.getYear());
        if (distance < bestDistance
            || (distance == bestDistance && mostRecentYear > bestMostRecentYear)) {
          bestFirst = first;
          bestSecond = second;
          bestDistance = distance;
          bestMostRecentYear = mostRecentYear;
        }
      }
    }
    return new Evaluation[] {bestFirst, bestSecond};
  }

  private static EvaluationComparisonRow createOneSidedRow(
      Evaluation first, Evaluation second) {
    return createRow(first, second, false);
  }

  private static EvaluationComparisonRow createRow(
      Evaluation first, Evaluation second, boolean yearMismatch) {
    return new EvaluationComparisonRow(
        first == null ? null : first.getYear(),
        second == null ? null : second.getYear(),
        first == null ? null : first.getCurrentScore(),
        second == null ? null : second.getCurrentScore(),
        first == null ? null : first.getProactiveScore(),
        second == null ? null : second.getProactiveScore(),
        first == null ? null : first.getReactiveScore(),
        second == null ? null : second.getReactiveScore(),
        yearMismatch);
  }

  private static String buildSummary(
      Building first,
      Building second,
      List<EvaluationComparisonRow> rows,
      boolean yearMismatch) {
    if (first.getEvaluationHistory().isEmpty() && second.getEvaluationHistory().isEmpty()) {
      return "Neither building has evaluation history available for comparison.";
    }
    if (first.getEvaluationHistory().isEmpty()) {
      return "Only the second building has evaluation history available.";
    }
    if (second.getEvaluationHistory().isEmpty()) {
      return "Only the first building has evaluation history available.";
    }
    EvaluationComparisonRow latest = rows.get(rows.size() - 1);
    Integer difference = latest.getCurrentScoreDifference();
    if (difference == null) {
      return "A current-score difference cannot be calculated because a score is unavailable.";
    }
    String relation;
    if (difference > 0) {
      relation = "The first building's current score is " + difference
          + " points higher than the second building's.";
    } else if (difference < 0) {
      relation = "The second building's current score is " + Math.abs(difference)
          + " points higher than the first building's.";
    } else {
      relation = "The buildings have equal current scores in the selected comparison.";
    }
    if (yearMismatch) {
      return relation + " The closest available evaluation years are "
          + latest.getFirstYear() + " and " + latest.getSecondYear() + ".";
    }
    return relation + " The comparison year is " + latest.getFirstYear() + ".";
  }

  private static String buildMessage(
      Building first, Building second, boolean yearMismatch, DataStatus status) {
    List<String> messages = new ArrayList<>();
    if (first.getEvaluationHistory().isEmpty() || second.getEvaluationHistory().isEmpty()) {
      messages.add("One or both buildings have no evaluation history; available data is shown.");
    }
    if (yearMismatch) {
      messages.add("No evaluation years overlap; the closest available years are compared.");
    }
    if (status.truncated) {
      messages.add("Some retrieved data was truncated; ward benchmarks may be unavailable.");
    }
    if (status.fromCache) {
      messages.add("Offline cached data was used and may be out of date.");
    }
    if (messages.isEmpty()) {
      messages.add("Comparison calculated from the available evaluation histories.");
    }
    return String.join(" ", messages);
  }

  /** Accumulates whether any repository lookup used cached or truncated data. */
  private static final class DataStatus {
    private boolean fromCache;
    private boolean truncated;

    private DataStatus(BuildingLookupResult first, BuildingLookupResult second) {
      include(first);
      include(second);
    }

    private void include(BuildingLookupResult result) {
      fromCache |= result.isFromCache();
      truncated |= result.isTruncated();
    }
  }
}
