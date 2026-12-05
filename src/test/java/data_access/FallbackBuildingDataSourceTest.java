package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Tests live-first search with cache fallback. */
class FallbackBuildingDataSourceTest {

  @Test
  void liveResultsAreReturnedWithoutReadingCache() {
    BuildingSearchResult liveResult = new BuildingSearchResult(List.of(building("1")), false);
    CountingSource live = new CountingSource(liveResult, null);
    CountingSource cached = new CountingSource(
        new BuildingSearchResult(List.of(building("2")), true), null);
    FallbackBuildingDataSource source = new FallbackBuildingDataSource(live, cached);

    BuildingSearchResult result = source.search("BALLIOL");

    assertSame(liveResult, result);
    assertEquals(1, live.calls);
    assertEquals(0, cached.calls);
  }

  @Test
  void liveFailureFallsBackToCachedResults() {
    CountingSource live = new CountingSource(null, new BuildingDataAccessException("offline"));
    BuildingSearchResult cachedResult = new BuildingSearchResult(List.of(building("2")), true);
    CountingSource cached = new CountingSource(cachedResult, null);
    FallbackBuildingDataSource source = new FallbackBuildingDataSource(live, cached);

    BuildingSearchResult result = source.search("BALLIOL");

    assertSame(cachedResult, result);
    assertTrue(result.isFromCache());
    assertEquals("2", result.getBuildings().get(0).getRsn());
    assertEquals(1, live.calls);
    assertEquals(1, cached.calls);
  }

  @Test
  void emptyLiveResultDoesNotFallBack() {
    BuildingSearchResult liveResult = new BuildingSearchResult(List.of(), false);
    CountingSource live = new CountingSource(liveResult, null);
    CountingSource cached = new CountingSource(
        new BuildingSearchResult(List.of(building("2")), true), null);
    FallbackBuildingDataSource source = new FallbackBuildingDataSource(live, cached);

    BuildingSearchResult result = source.search("MARS");

    assertTrue(result.getBuildings().isEmpty());
    assertFalse(result.isFromCache());
    assertEquals(0, cached.calls);
  }

  @Test
  void cacheFailurePropagatesWhenLiveFails() {
    CountingSource live = new CountingSource(null, new BuildingDataAccessException("offline"));
    CountingSource cached = new CountingSource(
        null, new BuildingDataAccessException("cache missing"));
    FallbackBuildingDataSource source = new FallbackBuildingDataSource(live, cached);

    assertThrows(BuildingDataAccessException.class, () -> source.search("BALLIOL"));
  }

  @Test
  void queryIsPassedToBothSources() {
    CountingSource live = new CountingSource(null, new BuildingDataAccessException("offline"));
    CountingSource cached = new CountingSource(
        new BuildingSearchResult(List.of(), true), null);
    FallbackBuildingDataSource source = new FallbackBuildingDataSource(live, cached);

    source.search("4153770");

    assertEquals("4153770", live.lastQuery);
    assertEquals("4153770", cached.lastQuery);
  }

  private static Building building(String rsn) {
    return new Building(
        rsn, "1 FIRST ST", "12", "Toronto-St. Paul's", 1960, 10, 100, "PRIVATE",
        "", 43.7, -79.4);
  }

  private static final class CountingSource implements BuildingDataSource {
    private final BuildingSearchResult result;
    private final BuildingDataAccessException failure;
    private int calls;
    private String lastQuery;

    CountingSource(BuildingSearchResult result, BuildingDataAccessException failure) {
      this.result = result;
      this.failure = failure;
    }

    @Override
    public BuildingSearchResult search(String query) {
      calls++;
      lastQuery = query;
      if (failure != null) {
        throw failure;
      }
      return result;
    }
  }
}
