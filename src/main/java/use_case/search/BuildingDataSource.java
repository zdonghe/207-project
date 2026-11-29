package use_case.search;

/** Read-only search access to building records. */
public interface BuildingDataSource {
  /** Returns buildings matching a non-blank address, ward, or building ID query. */
  BuildingSearchResult search(String query);
}
