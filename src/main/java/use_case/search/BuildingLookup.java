package use_case.search;

import entity.Building;
import java.util.Optional;

/** Read-only lookup of building records by registration number. */
public interface BuildingLookup {
  /** Returns the building with the exact registration number, when present. */
  Optional<Building> findByRsn(String rsn);
}
