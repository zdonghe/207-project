package data_access;

import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Uses live building data first and falls back to the bundled cache. */
public final class FallbackBuildingDataSource implements BuildingDataSource {
  private final BuildingDataSource liveSource;
  private final BuildingDataSource cachedSource;

  /** Creates a source from a live source and a cache. */
  public FallbackBuildingDataSource(
      BuildingDataSource liveSource, BuildingDataSource cachedSource) {
    this.liveSource = liveSource;
    this.cachedSource = cachedSource;
  }

  @Override
  public BuildingSearchResult search(String query) {
    try {
      return liveSource.search(query);
    } catch (BuildingDataAccessException ex) {
      return cachedSource.search(query);
    }
  }
}
