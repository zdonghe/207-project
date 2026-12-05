package interface_adapter.view_history;

import use_case.view_history.HistoryInputBoundary;
import use_case.view_history.HistoryInputData;

/** Turns a building selection in the UI into a call to the detail use case. */
public final class HistoryController {
    private final HistoryInputBoundary interactor;

    /** Creates the controller. */
    public HistoryController(HistoryInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Shows the evaluation history of the building with the given RSN. */
    public void execute(String rsn) {
        interactor.execute(new HistoryInputData(rsn));
    }
}
