package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingSearchResult;

/** Tests the bundled offline building snapshot. */
class CachedBuildingRepositoryTest {
  private final CachedBuildingRepository repository = new CachedBuildingRepository();

  @Test
  void addressSearchReturnsCachedBuildings() {
    BuildingSearchResult result = repository.search("BALLIOL");

    assertEquals(10, result.getBuildings().size());
    assertTrue(result.isFromCache());
  }

  @Test
  void buildingIdSearchReturnsLatestEvaluation() {
    BuildingSearchResult result = repository.search("4153770");

    assertEquals(1, result.getBuildings().size());
    Building building = result.getBuildings().get(0);
    assertEquals("44 BALLIOL ST", building.getAddress());
    assertEquals(2, building.getEvaluationHistory().size());
    assertEquals(81, building.getLatestEvaluation().orElseThrow().getCurrentScore().intValue());
    assertEquals(2026, building.getLatestEvaluation().orElseThrow().getYear());
  }

  @Test
  void buildingIdMustMatchExactly() {
    assertTrue(repository.search("415377").getBuildings().isEmpty());
  }

  @Test
  void wardSearchReturnsCachedBuildings() {
    BuildingSearchResult result = repository.search("12");

    assertEquals(8, result.getBuildings().size());
    assertTrue(result.isFromCache());
  }

  @Test
  void wardNameSearchIgnoresCase() {
    BuildingSearchResult result = repository.search("don valley west");

    assertEquals(2, result.getBuildings().size());
  }

  @Test
  void addressSearchIgnoresPunctuation() {
    BuildingSearchResult result = repository.search("44 BALLIOL ST.");

    assertEquals(1, result.getBuildings().size());
  }

  @Test
  void addressVariantsMatchCachedBuilding() {
    assertEquals(1, repository.search("44 Balliol Street").getBuildings().size());
    assertEquals(1, repository.search("44 Balliol St Unit 5").getBuildings().size());
    assertEquals(1, repository.search("44 Balliol St Apt. 5").getBuildings().size());
  }

  @Test
  void wardSearchAcceptsWardPrefix() {
    BuildingSearchResult result = repository.search("Ward 12");

    assertEquals(8, result.getBuildings().size());
  }

  @Test
  void wardNameSearchIgnoresPunctuation() {
    BuildingSearchResult result = repository.search("Toronto St Paul's");

    assertEquals(8, result.getBuildings().size());
  }

  @Test
  void scoresDoNotCreateMatches() {
    assertTrue(repository.search("81").getBuildings().isEmpty());
  }

  @Test
  void unknownQueryReturnsEmptyCachedResult() {
    BuildingSearchResult result = repository.search("MARS");

    assertTrue(result.getBuildings().isEmpty());
    assertTrue(result.isFromCache());
  }

  @Test
  void blankQueryReturnsEmptyCachedResult() {
    BuildingSearchResult result = repository.search("  ");

    assertTrue(result.getBuildings().isEmpty());
    assertTrue(result.isFromCache());
  }

  @Test
  void missingResourceThrows() {
    CachedBuildingRepository missing =
        new CachedBuildingRepository("/data/does-not-exist.json");

    assertThrows(BuildingDataAccessException.class, () -> missing.search("BALLIOL"));
  }

  @Test
  void malformedResourceThrows() {
    CachedBuildingRepository malformed =
        new CachedBuildingRepository("/data/malformed.json");

    assertThrows(BuildingDataAccessException.class, () -> malformed.search("BALLIOL"));
  }

  @Test
  void cachedSnapshotContainsEvaluationItems() {
    Building building = repository.search("4153770").getBuildings().get(0);

    assertFalse(building.getLatestEvaluation().orElseThrow().getItems().isEmpty());
  }
}
