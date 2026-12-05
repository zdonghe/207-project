package use_case.compare;

import entity.Building;
import java.util.List;

/** Building lookup results together with their data-source status. */
public final class BuildingLookupResult {
  private final List<Building> buildings;
  private final boolean fromCache;
  private final boolean truncated;

  /** Creates a lookup result. */
  public BuildingLookupResult(List<Building> buildings, boolean fromCache, boolean truncated) {
    this.buildings = buildings == null ? List.of() : List.copyOf(buildings);
    this.fromCache = fromCache;
    this.truncated = truncated;
  }

  public List<Building> getBuildings() {
    return buildings;
  }

  public boolean isFromCache() {
    return fromCache;
  }

  public boolean isTruncated() {
    return truncated;
  }
}
