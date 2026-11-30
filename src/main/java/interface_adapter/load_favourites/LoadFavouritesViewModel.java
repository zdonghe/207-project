package interface_adapter.load_favourites;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * The ViewModel for the Load Favourites use case.
 * Stores the current state and notifies the view
 * when the state changes.
 */
public class LoadFavouritesViewModel {

    private LoadFavouritesState state = new LoadFavouritesState();

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    /**
     * Returns the current state of the Load Favourites use case.
     *
     * @return the current LoadFavouritesState
     */
    public LoadFavouritesState getState() {
        return state;
    }

    /**
     * Updates the current state.
     *
     * @param state the new state
     */
    public void setState(LoadFavouritesState state) {
        this.state = state;
    }

    /**
     * Notifies registered listeners that the state has changed.
     */
    public void firePropertyChanged() {
        support.firePropertyChange("state", null, state);
    }

    /**
     * Registers a listener for changes to the ViewModel.
     *
     * @param listener the listener to register
     */
    public void addPropertyChangeListener(
            PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /**
     * Removes a registered property change listener.
     *
     * @param listener the listener to remove
     */
    public void removePropertyChangeListener(
            PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }
}
