package interface_adapter.search;

import java.util.List;

/** Immutable state for the search screen. */
public final class SearchState {
  private final List<SearchRow> rows;
  private final String message;

  /** Creates search state from result rows and a status message. */
  public SearchState(List<SearchRow> rows, String message) {
    this.rows = rows == null ? List.of() : List.copyOf(rows);
    this.message = message == null ? "" : message;
  }

  public List<SearchRow> getRows() {
    return rows;
  }

  public String getMessage() {
    return message;
  }
}
