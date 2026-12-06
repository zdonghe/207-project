package data_access.load_favourites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Unit tests for the search-backed favourite building lookup. */
class SearchFavouriteBuildingLookupTest {

  @Test
  void findsTheBuildingWithTheExactRsn() {
    FakeDataSource dataSource = new FakeDataSource();
    dataSource.buildings.add(building("99999"));
    dataSource.buildings.add(building("12345"));
    SearchFavouriteBuildingLookup lookup =
        new SearchFavouriteBuildingLookup(dataSource);

    Optional<Building> result = lookup.findByRsn("12345");

    assertTrue(result.isPresent());
    assertEquals("12345", result.orElseThrow().getRsn());
    assertEquals(1, dataSource.calls);
  }

  @Test
  void returnsEmptyWhenTheBuildingIsMissing() {
    FakeDataSource dataSource = new FakeDataSource();
    dataSource.buildings.add(building("99999"));
    SearchFavouriteBuildingLookup lookup =
        new SearchFavouriteBuildingLookup(dataSource);

    assertTrue(lookup.findByRsn("12345").isEmpty());
  }

  @Test
  void blankRsnDoesNotCallTheDataSource() {
    FakeDataSource dataSource = new FakeDataSource();
    SearchFavouriteBuildingLookup lookup =
        new SearchFavouriteBuildingLookup(dataSource);

    assertTrue(lookup.findByRsn(null).isEmpty());
    assertTrue(lookup.findByRsn("   ").isEmpty());
    assertEquals(0, dataSource.calls);
  }

  @Test
  void dataAccessFailurePropagates() {
    FakeDataSource dataSource = new FakeDataSource();
    dataSource.fail = true;
    SearchFavouriteBuildingLookup lookup =
        new SearchFavouriteBuildingLookup(dataSource);

    assertThrows(
        BuildingDataAccessException.class,
        () -> lookup.findByRsn("12345"));
  }

  private static Building building(String rsn) {
    return new Building(
        rsn, "1 TEST ST", "12", "Test Ward", 1950, 1, 1,
        "PRIVATE", "", 0.0, 0.0);
  }

  private static final class FakeDataSource implements BuildingDataSource {
    private final List<Building> buildings = new ArrayList<>();
    private boolean fail;
    private int calls;

    @Override
    public BuildingSearchResult search(String query) {
      calls++;
      if (fail) {
        throw new BuildingDataAccessException("Simulated data access failure");
      }
      return new BuildingSearchResult(buildings, false);
    }
  }
}
