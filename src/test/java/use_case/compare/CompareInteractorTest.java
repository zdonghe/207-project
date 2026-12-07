package use_case.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;


/** Tests comparison calculations without HTTP, JSON, Swing, or a live data source. */
class CompareInteractorTest {

  @Test
  void rejectsNullInputBlankIdsAndIdenticalBuildingIds() {
    CapturingOutput output = new CapturingOutput();
    FakeRepository repository = new FakeRepository(List.of(building("1", "1", 2024, 80)));
    CompareInteractor interactor = new CompareInteractor(repository, output);

    interactor.execute(null);
    assertTrue(output.error.contains("Select two buildings"));
    interactor.execute(new CompareInputData(" ", "2"));
    assertTrue(output.error.contains("Select two buildings"));
    interactor.execute(new CompareInputData("1", " "));
    assertTrue(output.error.contains("Select two buildings"));
    interactor.execute(new CompareInputData("1", "1"));
    assertTrue(output.error.contains("different buildings"));
    interactor.execute(new CompareInputData("1", "1 "));
    assertTrue(output.error.contains("different buildings"));
    assertEquals(0, repository.rsnCalls);
  }

  @Test
  void alignsEveryCommonEvaluationYearAndCalculatesDifferences() {
    Building first = building("1", "1", 2023, 70);
    first.addEvaluation(evaluation("1", 2024, 80));
    Building second = building("2", "1", 2023, 60);
    second.addEvaluation(evaluation("2", 2024, 75));
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertNotNull(output.result);
    assertEquals(2, output.result.getEvaluationRows().size());
    EvaluationComparisonRow latest = output.result.getEvaluationRows().get(1);
    assertEquals(2024, latest.getFirstYear().intValue());
    assertEquals(2024, latest.getSecondYear().intValue());
    assertEquals(5, latest.getCurrentScoreDifference().intValue());
    assertEquals(5, latest.getProactiveScoreDifference().intValue());
    assertEquals(5, latest.getReactiveScoreDifference().intValue());
    assertFalse(latest.isYearMismatch());
    assertTrue(output.result.getSummary().contains("5 points higher"));
    assertTrue(output.result.getSummary().contains("2024"));
  }

  @Test
  void selectsLatestDatedEvaluationWhenSeveralRecordsShareAYear() {
    Building first = buildingWithoutEvaluations("1", "1");
    first.addEvaluation(new Evaluation(
        "1", 2024, null, 60, 50, 40, List.of()));
    first.addEvaluation(new Evaluation(
        "1", 2024, LocalDate.of(2024, 9, 1), 80, 70, 60, List.of()));
    first.addEvaluation(new Evaluation(
        "1", 2024, LocalDate.of(2024, 10, 1), 90, 80, 70, List.of()));
    Building second = building("2", "1", 2024, 75);
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertEquals(90, output.result.getEvaluationRows().get(0)
        .getFirstCurrentScore().intValue());
  }

  @Test
  void usesClosestYearsAndLabelsMismatchWhenNoYearsOverlap() {
    Building first = building("1", "1", 2022, 70);
    Building second = building("2", "1", 2024, 80);
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertNotNull(output.result);
    assertEquals(1, output.result.getEvaluationRows().size());
    EvaluationComparisonRow row = output.result.getEvaluationRows().get(0);
    assertEquals(2022, row.getFirstYear().intValue());
    assertEquals(2024, row.getSecondYear().intValue());
    assertTrue(row.isYearMismatch());
    assertTrue(output.result.getMessage().contains("No evaluation years overlap"));
    assertTrue(output.result.getSummary().contains("closest available evaluation years"));
  }

  @Test
  void prefersMostRecentPairWhenClosestYearDistanceTies() {
    Building first = building("1", "1", 2020, 70);
    first.addEvaluation(evaluation("1", 2024, 80));
    Building second = building("2", "1", 2021, 60);
    second.addEvaluation(evaluation("2", 2025, 75));
    CapturingOutput output = compare(first, second, List.of(first, second));

    EvaluationComparisonRow row = output.result.getEvaluationRows().get(0);
    assertEquals(2024, row.getFirstYear().intValue());
    assertEquals(2025, row.getSecondYear().intValue());
  }

  @Test
  void keepsAvailableHistoryWhenSecondBuildingHasNoEvaluations() {
    Building first = building("1", "1", 2024, 80);
    Building second = buildingWithoutEvaluations("2", "1");
    CapturingOutput output = compare(first, second, List.of(first, second));

    EvaluationComparisonRow row = output.result.getEvaluationRows().get(0);
    assertEquals(2024, row.getFirstYear().intValue());
    assertNull(row.getSecondYear());
    assertNull(row.getCurrentScoreDifference());
    assertTrue(output.result.getSummary().contains("Only the first building"));
  }

  @Test
  void keepsAvailableHistoryWhenOneBuildingHasNoEvaluations() {
    Building first = buildingWithoutEvaluations("1", "1");
    Building second = building("2", "1", 2024, 80);
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertNotNull(output.result);
    assertEquals(1, output.result.getEvaluationRows().size());
    EvaluationComparisonRow row = output.result.getEvaluationRows().get(0);
    assertNull(row.getFirstYear());
    assertEquals(2024, row.getSecondYear().intValue());
    assertNull(row.getCurrentScoreDifference());
    assertTrue(output.result.getMessage().contains("no evaluation history"));
    assertTrue(output.result.getSummary().contains("Only the second building"));
  }

  @Test
  void calculatesWardAverageFromAtLeastThreeOtherBuildings() {
    Building first = building("1", "1", 2024, 90);
    Building second = building("2", "1", 2024, 70);
    List<Building> wardBuildings = new ArrayList<>(List.of(
        first, second,
        building("3", "1", 2024, 80),
        building("4", "1", 2024, 70),
        building("5", "1", 2024, 90)));
    CapturingOutput output = compare(first, second, wardBuildings);

    WardBenchmarkData benchmark = output.result.getFirstBuilding().getWardBenchmark();
    assertTrue(benchmark.isAvailable());
    assertEquals(4, benchmark.getPeerBuildingCount());
    assertEquals(77.5, benchmark.getAverageCurrentScore(), 0.001);
    assertEquals(12.5, benchmark.getDifferenceFromAverage(), 0.001);
  }

  @Test
  void hidesWardBenchmarkWhenTooFewPeersExist() {
    Building first = building("1", "1", 2024, 90);
    Building second = building("2", "1", 2024, 70);
    CapturingOutput output = compare(first, second, List.of(first, second));

    WardBenchmarkData benchmark = output.result.getFirstBuilding().getWardBenchmark();
    assertFalse(benchmark.isAvailable());
    assertEquals(1, benchmark.getPeerBuildingCount());
    assertTrue(benchmark.getMessage().contains("At least 3"));
  }

  @Test
  void reportsCachedDataAndDoesNotTreatMissingBuildingAsEmptyHistory() {
    Building first = building("1", "1", 2024, 90);
    Building second = building("2", "1", 2024, 70);
    FakeRepository repository = new FakeRepository(List.of(first, second));
    repository.fromCache = true;
    CapturingOutput output = new CapturingOutput();
    new CompareInteractor(repository, output).execute(new CompareInputData("1", "2"));

    assertTrue(output.result.isFromCache());
    assertTrue(output.result.getMessage().contains("Offline cached data"));

    CapturingOutput missingOutput = new CapturingOutput();
    new CompareInteractor(new FakeRepository(List.of(first)), missingOutput)
        .execute(new CompareInputData("1", "999"));
    assertNull(missingOutput.result);
    assertTrue(missingOutput.error.contains("second selected building"));
  }

  @Test
  void summaryDescribesEqualAndSecondBuildingHigherScores() {
    Building first = building("1", "1", 2024, 80);
    Building equal = building("2", "1", 2024, 80);
    CapturingOutput equalOutput = compare(first, equal, List.of(first, equal));
    assertTrue(equalOutput.result.getSummary().contains("equal current scores"));

    Building lower = building("3", "1", 2024, 70);
    CapturingOutput lowerOutput = compare(first, lower, List.of(first, lower));
    assertTrue(lowerOutput.result.getSummary().contains("10 points higher"));
    assertTrue(lowerOutput.result.getSummary().contains("second building"));
  }

  @Test
  void summaryExplainsWhenNeitherBuildingHasHistory() {
    Building first = buildingWithoutEvaluations("1", "1");
    Building second = buildingWithoutEvaluations("2", "1");
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertTrue(output.result.getEvaluationRows().isEmpty());
    assertTrue(output.result.getSummary().contains("Neither building"));
  }

  @Test
  void handlesBuildingsWithoutWardInformation() {
    Building first = building("1", "", 2024, 80);
    Building second = building("2", "", 2024, 70);
    CapturingOutput output = compare(first, second, List.of(first, second));

    assertFalse(output.result.getFirstBuilding().getWardBenchmark().isAvailable());
    assertTrue(output.result.getFirstBuilding().getWardBenchmark()
        .getMessage().contains("Ward information"));
  }

  @Test
  void hidesBenchmarkForTruncatedWardResultsAndReportsTruncation() {
    Building first = building("1", "1", 2024, 80);
    Building second = building("2", "1", 2024, 70);
    FakeRepository repository = new FakeRepository(List.of(first, second));
    repository.truncatedWard = true;
    CapturingOutput output = new CapturingOutput();
    new CompareInteractor(repository, output).execute(new CompareInputData("1", "2"));

    assertTrue(output.result.isTruncated());
    assertFalse(output.result.getFirstBuilding().getWardBenchmark().isAvailable());
    assertTrue(output.result.getMessage().contains("truncated"));
  }

  @Test
  void wardLookupFailureOrNullResultOnlyDisablesBenchmark() {
    Building first = building("1", "1", 2024, 80);
    Building second = building("2", "1", 2024, 70);
    FakeRepository failingRepository = new FakeRepository(List.of(first, second));
    failingRepository.failWard = true;
    CapturingOutput failed = new CapturingOutput();
    new CompareInteractor(failingRepository, failed).execute(new CompareInputData("1", "2"));
    assertNotNull(failed.result);
    assertFalse(failed.result.getFirstBuilding().getWardBenchmark().isAvailable());

    FakeRepository nullRepository = new FakeRepository(List.of(first, second));
    nullRepository.nullWardResult = true;
    CapturingOutput nullResult = new CapturingOutput();
    new CompareInteractor(nullRepository, nullResult).execute(new CompareInputData("1", "2"));
    assertNotNull(nullResult.result);
    assertTrue(nullResult.result.getSecondBuilding().getWardBenchmark()
        .getMessage().contains("could not be loaded"));
  }

  @Test
  void ignoresWardPeersWithoutLatestScoresAndAllowsNullBuildingScore() {
    Building first = buildingWithoutEvaluations("1", "1");
    first.addEvaluation(new Evaluation(
        "1", 2024, LocalDate.of(2024, 6, 1), null, null, null, List.of()));
    Building second = building("2", "1", 2024, 70);
    List<Building> wardBuildings = List.of(
        first, second,
        building("3", "1", 2024, 80),
        building("4", "1", 2024, 70),
        building("5", "1", 2024, 90),
        buildingWithoutEvaluations("6", "1"),
        buildingWithNullScore("7", "1"));
    CapturingOutput output = compare(first, second, wardBuildings);

    WardBenchmarkData benchmark = output.result.getFirstBuilding().getWardBenchmark();
    assertTrue(benchmark.isAvailable());
    assertNull(benchmark.getDifferenceFromAverage());
    assertEquals(4, benchmark.getPeerBuildingCount());
    assertTrue(output.result.getSummary().contains("cannot be calculated"));
  }

  @Test
  void reportsFirstBuildingMissingAndHandlesNullRepositoryLookup() {
    Building second = building("2", "1", 2024, 70);
    CapturingOutput firstMissing = new CapturingOutput();
    new CompareInteractor(new FakeRepository(List.of(second)), firstMissing)
        .execute(new CompareInputData("404", "2"));
    assertTrue(firstMissing.error.contains("first selected building"));

    FakeRepository nullLookupRepository = new FakeRepository(List.of(second));
    nullLookupRepository.nullRsn = "404";
    CapturingOutput nullLookup = new CapturingOutput();
    new CompareInteractor(nullLookupRepository, nullLookup)
        .execute(new CompareInputData("404", "2"));
    assertTrue(nullLookup.error.contains("first selected building"));
  }

  @Test
  void reportsBothBuildingsMissing() {
    CapturingOutput output = new CapturingOutput();
    new CompareInteractor(new FakeRepository(List.of()), output)
        .execute(new CompareInputData("404", "405"));

    assertTrue(output.error.contains("Neither selected building"));
  }

  @Test
  void repositoryFailureIsPresentedAsError() {
    FakeRepository repository = new FakeRepository(List.of());
    repository.fail = true;
    CapturingOutput output = new CapturingOutput();

    new CompareInteractor(repository, output).execute(new CompareInputData("1", "2"));

    assertNull(output.result);
    assertTrue(output.error.contains("Could not retrieve"));
  }

  private static CapturingOutput compare(
      Building first, Building second, List<Building> wardBuildings) {
    FakeRepository repository = new FakeRepository(List.of(first, second));
    repository.wardBuildings = wardBuildings;
    CapturingOutput output = new CapturingOutput();
    new CompareInteractor(repository, output).execute(
        new CompareInputData(first.getRsn(), second.getRsn()));
    return output;
  }

  private static Building building(String rsn, String ward, int year, int score) {
    Building building = buildingWithoutEvaluations(rsn, ward);
    building.addEvaluation(evaluation(rsn, year, score));
    return building;
  }

  private static Building buildingWithNullScore(String rsn, String ward) {
    Building building = buildingWithoutEvaluations(rsn, ward);
    building.addEvaluation(new Evaluation(
        rsn, 2024, LocalDate.of(2024, 6, 1), null, 50, 60, List.of()));
    return building;
  }

  private static Building buildingWithoutEvaluations(String rsn, String ward) {
    return new Building(
        rsn, rsn + " TEST ST", ward, "Test Ward", 2000, 10, 100, "PRIVATE",
        "", 43.7, -79.4);
  }

  private static Evaluation evaluation(String rsn, int year, int score) {
    return new Evaluation(
        rsn, year, LocalDate.of(year, 6, 1), score, score - 5, score - 10, List.of());
  }

  private static final class FakeRepository implements EvaluationRepository {
    private final List<Building> buildings;
    private List<Building> wardBuildings;
    private int rsnCalls;
    private boolean fromCache;
    private boolean truncated;
    private boolean truncatedWard;
    private boolean fail;
    private boolean failWard;
    private boolean nullWardResult;
    private String nullRsn;

    private FakeRepository(List<Building> buildings) {
      this.buildings = buildings;
      this.wardBuildings = buildings;
    }

    @Override
    public BuildingLookupResult findByRsn(String rsn) {
      rsnCalls++;
      if (rsn.equals(nullRsn)) {
        return null;
      }
      if (fail) {
        throw new EvaluationDataAccessException("source unavailable", new RuntimeException());
      }
      List<Building> matches = buildings.stream()
          .filter(building -> building.getRsn().equals(rsn))
          .collect(Collectors.toList());
      return new BuildingLookupResult(matches, fromCache, truncated);
    }

    @Override
    public BuildingLookupResult findByWard(String ward) {
      if (failWard) {
        throw new EvaluationDataAccessException("ward source unavailable", new RuntimeException());
      }
      if (nullWardResult) {
        return null;
      }
      List<Building> matches = wardBuildings.stream()
          .filter(building -> building.getWard().equals(ward))
          .collect(Collectors.toList());
      return new BuildingLookupResult(matches, fromCache, truncatedWard);
    }
  }

  private static final class CapturingOutput implements CompareOutputBoundary {
    private CompareOutputData result;
    private String error;

    @Override
    public void present(CompareOutputData outputData) {
      result = outputData;
      error = null;
    }

    @Override
    public void presentError(String message) {
      result = null;
      error = message;
    }
  }
}
