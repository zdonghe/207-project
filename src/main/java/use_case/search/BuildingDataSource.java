package use_case.search;

import entity.Building;
import java.util.List;

/** Read-only search access to building records. */
public interface BuildingDataSource {
  /** Returns buildings matching a non-blank address, ward, or building ID query. */
  List<Building> search(String query);
}
