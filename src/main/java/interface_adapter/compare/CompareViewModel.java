package interface_adapter.compare;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Observable comparison state to be consumed by a future CompareView. */
public final class CompareViewModel {
  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private CompareState state = new CompareState(null, "", false);

  /** Registers a listener for comparison state changes. */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Removes a registered comparison state listener. */
  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }

  /** Replaces the state and notifies observers. */
  public void setState(CompareState newState) {
    CompareState oldState = state;
    state = newState == null ? new CompareState(null, "", false) : newState;
    support.firePropertyChange("state", oldState, state);
  }

  public CompareState getState() {
    return state;
  }
}
