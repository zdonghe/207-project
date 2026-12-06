package use_case.search;

/** Search request data. A blank query is invalid. */
public final class SearchInputData {
  private final String query;

  /** Creates a search request. */
  public SearchInputData(String query) {
    this.query = query == null ? "" : query.trim();
  }

  public String getQuery() {
    return query;
  }
}
