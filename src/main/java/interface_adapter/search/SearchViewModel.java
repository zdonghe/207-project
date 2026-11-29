package interface_adapter.search;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** Observable state for the search screen. */
public final class SearchViewModel {
  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private List<SearchRow> rows = List.of();
  private String message = "";

  /** Registers a listener for results and message changes. */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Replaces the result rows. */
  public void setRows(List<SearchRow> newRows) {
    List<SearchRow> oldRows = rows;
    rows = newRows == null ? List.of() : List.copyOf(newRows);
    support.firePropertyChange("rows", oldRows, rows);
  }

  /** Replaces the status message. */
  public void setMessage(String newMessage) {
    String oldMessage = message;
    message = newMessage == null ? "" : newMessage;
    support.firePropertyChange("message", oldMessage, message);
  }

  public List<SearchRow> getRows() {
    return rows;
  }

  public String getMessage() {
    return message;
  }
}
