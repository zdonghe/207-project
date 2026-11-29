package interface_adapter.search;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Observable state for the search screen. */
public final class SearchViewModel {
  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private SearchState state = new SearchState(null, "");

  /** Registers a listener for state changes. */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Removes a registered state listener. */
  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }

  /** Replaces the full search state and notifies listeners once. */
  public void setState(SearchState newState) {
    SearchState oldState = state;
    state = newState == null ? new SearchState(null, "") : newState;
    support.firePropertyChange("state", oldState, state);
  }

  public SearchState getState() {
    return state;
  }
}
