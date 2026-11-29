package use_case.search;

import entity.Building;
import java.util.List;

/** Search results together with their cache status. */
public final class BuildingSearchResult {
  private final List<Building> buildings;
  private final boolean fromCache;

  /** Creates search results from matching buildings and their cache status. */
  public BuildingSearchResult(List<Building> buildings, boolean fromCache) {
    this.buildings = buildings == null ? List.of() : List.copyOf(buildings);
    this.fromCache = fromCache;
  }

  /** Returns the matching buildings. */
  public List<Building> getBuildings() {
    return buildings;
  }

  /** Returns whether the results came from cached data. */
  public boolean isFromCache() {
    return fromCache;
  }
}
