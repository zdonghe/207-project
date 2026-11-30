package use_case.search;

import entity.Building;
import java.util.List;

/** Search results together with their cache and truncation status. */
public final class BuildingSearchResult {
  private final List<Building> buildings;
  private final boolean fromCache;
  private final boolean truncated;

  /** Creates complete search results from matching buildings and their cache status. */
  public BuildingSearchResult(List<Building> buildings, boolean fromCache) {
    this(buildings, fromCache, false);
  }

  /** Creates search results with cache and truncation status. */
  public BuildingSearchResult(
      List<Building> buildings, boolean fromCache, boolean truncated) {
    this.buildings = buildings == null ? List.of() : List.copyOf(buildings);
    this.fromCache = fromCache;
    this.truncated = truncated;
  }

  /** Returns the matching buildings. */
  public List<Building> getBuildings() {
    return buildings;
  }

  /** Returns whether the results came from cached data. */
  public boolean isFromCache() {
    return fromCache;
  }

  /** Returns whether the data source returned only part of the available records. */
  public boolean isTruncated() {
    return truncated;
  }
}
