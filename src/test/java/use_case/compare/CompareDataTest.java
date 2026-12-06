package use_case.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests immutable comparison request and response data objects. */
class CompareDataTest {

  @Test
  void inputDataTrimsIdsAndConvertsNullToBlank() {
    CompareInputData input = new CompareInputData(" 100 ", null);

    assertEquals("100", input.getFirstRsn());
    assertEquals("", input.getSecondRsn());
    assertEquals("", new CompareInputData(null, "200").getFirstRsn());
  }

  @Test
  void lookupResultCopiesItsListAndExposesSourceStatus() {
    Building building = building("1", "12");
    BuildingLookupResult result = new BuildingLookupResult(List.of(building), true, true);

    assertEquals(List.of(building), result.getBuildings());
    assertTrue(result.isFromCache());
    assertTrue(result.isTruncated());
    assertTrue(new BuildingLookupResult(null, false, false).getBuildings().isEmpty());
  }

  @Test
  void comparisonBuildingDataExposesProfileAndLatestEvaluation() {
    Building building = building("1", "12");
    building.addEvaluation(new Evaluation(
        "1", 2024, LocalDate.of(2024, 6, 1), 81, 71, 91, List.of()));
    WardBenchmarkData benchmark = new WardBenchmarkData(
        "12", true, 75.0, 4, 6.0, "benchmark");
    CompareBuildingData data = new CompareBuildingData(building, benchmark);

    assertEquals("1", data.getRsn());
    assertEquals("1 TEST ST", data.getAddress());
    assertEquals("12", data.getWard());
    assertEquals("Test Ward", data.getWardName());
    assertEquals(2024, data.getLatestYear().intValue());
    assertEquals(81, data.getLatestCurrentScore().intValue());
    assertEquals(1, data.getEvaluationCount());
    assertTrue(data.hasEvaluationData());
    assertEquals(benchmark, data.getWardBenchmark());

    CompareBuildingData empty = new CompareBuildingData(
        buildingWithoutHistory("2", "12"), benchmark);
    assertNull(empty.getLatestYear());
    assertNull(empty.getLatestCurrentScore());
    assertFalse(empty.hasEvaluationData());
  }

  @Test
  void wardBenchmarkNormalizesNullableTextAndExposesValues() {
    WardBenchmarkData benchmark = new WardBenchmarkData(
        null, true, 78.5, 5, 2.5, null);

    assertEquals("", benchmark.getWard());
    assertTrue(benchmark.isAvailable());
    assertEquals(78.5, benchmark.getAverageCurrentScore(), 0.001);
    assertEquals(5, benchmark.getPeerBuildingCount());
    assertEquals(2.5, benchmark.getDifferenceFromAverage(), 0.001);
    assertEquals("", benchmark.getMessage());
  }

  @Test
  void evaluationComparisonRowCalculatesAllDifferencesAndHandlesMissingScores() {
    EvaluationComparisonRow row = new EvaluationComparisonRow(
        2024, 2024, 80, 75, 70, 60, 90, 85, false);

    assertEquals(2024, row.getFirstYear().intValue());
    assertEquals(2024, row.getSecondYear().intValue());
    assertEquals(80, row.getFirstCurrentScore().intValue());
    assertEquals(75, row.getSecondCurrentScore().intValue());
    assertEquals(70, row.getFirstProactiveScore().intValue());
    assertEquals(60, row.getSecondProactiveScore().intValue());
    assertEquals(90, row.getFirstReactiveScore().intValue());
    assertEquals(85, row.getSecondReactiveScore().intValue());
    assertEquals(5, row.getCurrentScoreDifference().intValue());
    assertEquals(10, row.getProactiveScoreDifference().intValue());
    assertEquals(5, row.getReactiveScoreDifference().intValue());
    assertFalse(row.isYearMismatch());

    EvaluationComparisonRow missing = new EvaluationComparisonRow(
        null, 2024, null, 75, null, 60, null, 85, true);
    assertNull(missing.getCurrentScoreDifference());
    assertNull(missing.getProactiveScoreDifference());
    assertNull(missing.getReactiveScoreDifference());
    assertTrue(missing.isYearMismatch());
  }

  @Test
  void outputDataExposesResultAndNormalizesNullableFields() {
    CompareOutputData output = new CompareOutputData(
        null, null, null, true, true, true, null, null);

    assertNull(output.getFirstBuilding());
    assertNull(output.getSecondBuilding());
    assertTrue(output.getEvaluationRows().isEmpty());
    assertTrue(output.isFromCache());
    assertTrue(output.isTruncated());
    assertTrue(output.isYearMismatch());
    assertEquals("", output.getSummary());
    assertEquals("", output.getMessage());
  }

  private static Building building(String rsn, String ward) {
    return new Building(
        rsn, "1 TEST ST", ward, "Test Ward", 2000, 10, 100, "PRIVATE",
        "", 43.7, -79.4);
  }

  private static Building buildingWithoutHistory(String rsn, String ward) {
    return building(rsn, ward);
  }
}
