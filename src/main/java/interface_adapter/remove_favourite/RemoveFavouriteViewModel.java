package interface_adapter.remove_favourite;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * View model for the Remove Favourite use case.
 */
public class RemoveFavouriteViewModel {

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private RemoveFavouriteState state = new RemoveFavouriteState();

  /**
   * Returns the current state.
   *
   * @return the remove favourite state
   */
  public RemoveFavouriteState getState() {
    return state;
  }

  /**
   * Updates the current state.
   *
   * @param state the new state
   */
  public void setState(RemoveFavouriteState state) {
    this.state = state;
  }

  /**
   * Notifies listeners that the state has changed.
   */
  public void firePropertyChanged() {
    support.firePropertyChange("state", null, state);
  }

  /**
   * Adds a listener for state changes.
   *
   * @param listener the listener to register
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
