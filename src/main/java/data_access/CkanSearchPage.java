package data_access;

import entity.Building;
import java.util.List;

/** One parsed CKAN search response with the total record count. */
public final class CkanSearchPage {
  private final List<Building> buildings;
  private final int totalRecords;

  /** Creates a parsed page. */
  public CkanSearchPage(List<Building> buildings, int totalRecords) {
    this.buildings = buildings == null ? List.of() : List.copyOf(buildings);
    this.totalRecords = totalRecords;
  }

  public List<Building> getBuildings() {
    return buildings;
  }

  public int getTotalRecords() {
    return totalRecords;
  }
}
