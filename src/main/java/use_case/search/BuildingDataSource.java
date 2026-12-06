package use_case.search;

/** Read-only search access to building records. */
public interface BuildingDataSource {
  /**
   * Returns buildings matching a non-blank address, ward, or building ID query.
   *
   * @param query the search text
   * @return matching buildings and whether they came from cache
   * @throws BuildingDataAccessException if the data cannot be loaded
   */
  BuildingSearchResult search(String query);
}
