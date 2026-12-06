package use_case.view_history;

/**
 * Input boundary of the view-building-evaluation-history use case.
 */
public interface HistoryInputBoundary {

  /**
   * Loads the building's registration and evaluation history and presents it.
   */
  void execute(HistoryInputData inputData);
}
