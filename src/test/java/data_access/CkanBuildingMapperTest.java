package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;

/** Tests CKAN response parsing and record grouping. */
class CkanBuildingMapperTest {
  private final CkanBuildingMapper mapper = new CkanBuildingMapper();

  @Test
  void mapsResponseAndGroupsEvaluationHistory() {
    String json = response(record2026(), record2024());

    List<Building> buildings = mapper.map(json);

    assertEquals(1, buildings.size());
    Building building = buildings.get(0);
    assertEquals("4153770", building.getRsn());
    assertEquals("44 BALLIOL ST", building.getAddress());
    assertEquals("12", building.getWard());
    assertEquals("Toronto-St. Paul's", building.getWardName());
    assertEquals(1957, building.getYearBuilt().intValue());
    assertEquals(4, building.getStoreys().intValue());
    assertEquals(30, building.getUnits().intValue());
    assertEquals("PRIVATE", building.getPropertyType());
    assertEquals(43.697956494, building.getLatitude(), 0.000000001);
    assertEquals(-79.39509423, building.getLongitude(), 0.000000001);

    List<Evaluation> history = building.getEvaluationHistory();
    assertEquals(2, history.size());
    assertEquals(2024, history.get(0).getYear());
    assertEquals(2026, history.get(1).getYear());
    assertEquals(81, building.getLatestEvaluation().orElseThrow().getCurrentScore().intValue());
    assertEquals(
        LocalDate.of(2026, 7, 10),
        building.getLatestEvaluation().orElseThrow().getCompletedOn());
  }

  @Test
  void mapsEvaluationItemsAndKeepsNotApplicableItems() {
    Building building = mapper.map(response(record2026())).get(0);
    Evaluation evaluation = building.getLatestEvaluation().orElseThrow();

    assertEquals(2, evaluation.getItems().size());
    assertEquals(3, evaluation.getItem("WINDOWS").orElseThrow().getScore().intValue());
    assertFalse(evaluation.getItem("FENCING").orElseThrow().isApplicable());
    assertTrue(evaluation.getItem("YEAR BUILT").isEmpty());
    assertTrue(evaluation.getItem("GRID").isEmpty());
    assertTrue(evaluation.getItem("NUMBERING OF PROPERTY").isEmpty());
  }

  @Test
  void parseExposesTotalRecords() {
    String json = "{\"success\":true,\"result\":{\"total\":20,\"records\":["
        + record2026() + "]}}";

    CkanSearchPage page = mapper.parse(json);

    assertEquals(20, page.getTotalRecords());
    assertEquals(1, page.getBuildings().size());
  }

  @Test
  void mapsJsonArrayOfRecordsInFirstSeenOrder() {
    String json = "[" + record("1", "1 FIRST ST", "2024", "70", "3", "N/A") + ","
        + record("2", "2 SECOND ST", "2025", "80", "2", "1") + "]";

    List<Building> buildings = mapper.map(json);

    assertEquals(2, buildings.size());
    assertEquals("1", buildings.get(0).getRsn());
    assertEquals("2", buildings.get(1).getRsn());
  }

  @Test
  void recordWithoutEvaluationCreatesBuildingWithoutHistory() {
    String json = "[{\"RSN\":\"123\",\"SITE ADDRESS\":\"1 FIRST ST\"}]";

    List<Building> buildings = mapper.map(json);

    assertEquals(1, buildings.size());
    assertTrue(buildings.get(0).getEvaluationHistory().isEmpty());
    assertNull(buildings.get(0).getYearBuilt());
    assertNull(buildings.get(0).getLatitude());
  }

  @Test
  void skipsBlankIdentifiersAndNonObjectEntries() {
    String json = "[{\"RSN\":\"\"},\"ignored\","
        + record("123", "1 FIRST ST", "2024", "70", "3", "N/A") + "]";

    List<Building> buildings = mapper.map(json);

    assertEquals(1, buildings.size());
    assertEquals("123", buildings.get(0).getRsn());
  }

  @Test
  void duplicateEvaluationForSameYearAndDateIsReplaced() {
    String first = record("123", "1 FIRST ST", "2024", "70", "3", "N/A");
    String corrected = record("123", "1 FIRST ST", "2024", "95", "3", "N/A");

    Building building = mapper.map("[" + first + "," + corrected + "]").get(0);

    assertEquals(1, building.getEvaluationHistory().size());
    assertEquals(95, building.getLatestEvaluation().orElseThrow().getCurrentScore().intValue());
  }

  @Test
  void ignoresInvalidScoresAndNonEvaluationColumns() {
    String json = "[{\"RSN\":\"123\",\"YEAR EVALUATED\":\"2024\","
        + "\"WINDOWS\":\"4\",\"FENCING\":\"oops\",\"POOLS\":\"N/A\","
        + "\"YEAR BUILT\":\"unknown\",\"LATITUDE\":\"bad\","
        + "\"EVALUATION COMPLETED ON\":\"not-a-date\"}]";

    Evaluation evaluation = mapper.map(json).get(0).getLatestEvaluation().orElseThrow();

    assertEquals(1, evaluation.getItems().size());
    assertTrue(evaluation.getItem("WINDOWS").isEmpty());
    assertTrue(evaluation.getItem("FENCING").isEmpty());
    assertFalse(evaluation.getItem("POOLS").orElseThrow().isApplicable());
    assertNull(evaluation.getCompletedOn());
  }

  @Test
  void rejectsNestedFieldValues() {
    String json = "[{\"RSN\":\"123\",\"SITE ADDRESS\":{\"value\":\"1 FIRST ST\"}}]";

    assertThrows(BuildingDataAccessException.class, () -> mapper.map(json));
  }

  @Test
  void rejectsBlankJson() {
    assertThrows(BuildingDataAccessException.class, () -> mapper.map(""));
    assertThrows(BuildingDataAccessException.class, () -> mapper.map(null));
  }

  @Test
  void rejectsMalformedJson() {
    assertThrows(BuildingDataAccessException.class, () -> mapper.map("not json"));
    assertThrows(BuildingDataAccessException.class, () -> mapper.map("42"));
  }

  @Test
  void rejectsUnsuccessfulResponse() {
    assertThrows(
        BuildingDataAccessException.class,
        () -> mapper.map("{\"success\":false,\"result\":{\"records\":[]}}"));
  }

  @Test
  void rejectsResponseWithoutResultOrRecords() {
    assertThrows(BuildingDataAccessException.class, () -> mapper.map("{\"success\":true}"));
    assertThrows(
        BuildingDataAccessException.class,
        () -> mapper.map("{\"success\":true,\"result\":{}}"));
  }

  @Test
  void acceptsEmptyRecordArray() {
    assertTrue(mapper.map("[]").isEmpty());
  }

  private static String response(String... records) {
    return "{\"success\":true,\"result\":{\"records\":["
        + String.join(",", records) + "]}}";
  }

  private static String record2026() {
    return record("4153770", "44 BALLIOL ST", "2026", "81", "3", "N/A");
  }

  private static String record2024() {
    return record("4153770", "44 BALLIOL ST", "2024", "66", "3", "2");
  }

  private static String record(
      String rsn,
      String address,
      String year,
      String score,
      String windows,
      String fencing) {
    return String.join("\n",
        "{",
        "\"_id\":972,",
        "\"RSN\":\"" + rsn + "\",",
        "\"YEAR REGISTERED\":\"2017\",",
        "\"YEAR BUILT\":1957,",
        "\"YEAR EVALUATED\":" + year + ",",
        "\"PROPERTY TYPE\":\"PRIVATE\",",
        "\"WARD\":\"12\",",
        "\"WARDNAME\":\"Toronto-St. Paul's\",",
        "\"SITE ADDRESS\":\"" + address + "\",",
        "\"CONFIRMED STOREYS\":\"4\",",
        "\"CONFIRMED UNITS\":\"30\",",
        "\"EVALUATION COMPLETED ON\":\"" + year + "-07-10\",",
        "\"CURRENT BUILDING EVAL SCORE\":\"" + score + "\",",
        "\"PROACTIVE BUILDING SCORE\":\"" + score + "\",",
        "\"CURRENT REACTIVE SCORE\":\"0\",",
        "\"NO OF AREAS EVALUATED\":39,",
        "\"NUMBERING OF PROPERTY\":\"3\",",
        "\"FENCING\":\"" + fencing + "\",",
        "\"WINDOWS\":\"" + windows + "\",",
        "\"GRID\":\"S1233\",",
        "\"LATITUDE\":\"43.697956494\",",
        "\"LONGITUDE\":\"-79.39509423\",",
        "\"X\":\"313240.055\",",
        "\"Y\":\"4839561.859\",",
        "\"rank\":0.057308756",
        "}");
  }
}
