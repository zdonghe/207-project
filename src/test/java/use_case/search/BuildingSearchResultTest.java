package use_case.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests cache status and immutability of building search results. */
class BuildingSearchResultTest {

  @Test
  void nullBuildingsBecomeEmptyList() {
    BuildingSearchResult result = new BuildingSearchResult(null, false);

    assertNotNull(result.getBuildings());
    assertTrue(result.getBuildings().isEmpty());
  }

  @Test
  void truncatedDefaultsToFalse() {
    BuildingSearchResult result = new BuildingSearchResult(null, false);

    assertFalse(result.isTruncated());
  }

  @Test
  void truncatedFlagIsExposed() {
    BuildingSearchResult result = new BuildingSearchResult(List.of(building("1")), false, true);

    assertTrue(result.isTruncated());
  }

  @Test
  void buildingsAreDefensivelyCopiedAndUnmodifiable() {
    List<Building> buildings = new ArrayList<>();
    buildings.add(building("1"));
    BuildingSearchResult result = new BuildingSearchResult(buildings, false);

    buildings.add(building("2"));

    assertEquals(1, result.getBuildings().size());
    assertEquals("1", result.getBuildings().get(0).getRsn());
    assertThrows(
        UnsupportedOperationException.class,
        () -> result.getBuildings().add(building("3")));
  }

  private static Building building(String rsn) {
    return new Building(
        rsn, "1 FIRST ST", "12", "Toronto-St. Paul's", 1960, 10, 100, "PRIVATE",
        "Test Management", 43.7, -79.4);
  }
}
