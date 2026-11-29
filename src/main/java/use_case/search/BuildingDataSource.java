package use_case.search;

import entity.Building;
import java.util.List;
import java.util.Optional;

/** Read-only access to building records. */
public interface BuildingDataSource {
  /** Returns buildings matching a non-blank address, ward, or building ID query. */
  List<Building> search(String query);

  /** Returns the building with the exact registration number, when present. */
  Optional<Building> findByRsn(String rsn);
}
