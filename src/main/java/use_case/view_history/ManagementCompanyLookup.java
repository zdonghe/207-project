package use_case.view_history;

import java.util.Optional;
import use_case.search.BuildingDataAccessException;

/**
 * Looks up a building's management company in the registration records.
 *
 * <p>The evaluation records do not carry this field, so the history use case asks the
 * registration data for it.
 */
public interface ManagementCompanyLookup {
  /**
   * Finds the management company registered for a building.
   *
   * @param rsn the building ID
   * @return the company name, or empty when none is recorded
   * @throws BuildingDataAccessException if the registration data cannot be loaded
   */
  Optional<String> findManagementCompany(String rsn);
}
