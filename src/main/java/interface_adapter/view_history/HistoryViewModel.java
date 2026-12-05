package interface_adapter.view_history;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/**
 * Observable state for the detail screen.
 *
 * <p>The presenter replaces the state, which notifies listeners once; the view listens for {@link
 * #STATE_PROPERTY} and redraws itself.
 */
public final class HistoryViewModel {
    /** Name of the property that changes whenever a new state is presented. */
    public static final String STATE_PROPERTY = "state";

    /** Column names of the score history table. */
    public static final List<String> HISTORY_COLUMNS =
            List.of("Year", "Completed", "Score", "Proactive", "Reactive", "Deficiencies");

    /** Column names of the category breakdown table. */
    public static final List<String> CATEGORY_COLUMNS =
            List.of("Category", "Item", "Score", "Severity");

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private HistoryState state = HistoryState.empty();

    /** Registers a listener for state changes. */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /** Removes a registered state listener. */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }

    /** Replaces the full detail state and notifies listeners once. */
    public void setState(HistoryState newState) {
        HistoryState oldState = state;
        state = newState == null ? HistoryState.empty() : newState;
        support.firePropertyChange(STATE_PROPERTY, oldState, state);
    }

    public HistoryState getState() {
        return state;
    }
}
