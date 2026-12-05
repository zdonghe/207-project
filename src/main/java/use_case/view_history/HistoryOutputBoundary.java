package use_case.view_history;

/**
 * Output boundary of the view-building-evaluation-history use case.
 */
public interface HistoryOutputBoundary {

  /**
   * Presents the building profile and its evaluation history.
   */
  void present(HistoryOutputData outputData);

  /**
   * Presents a message explaining why the history could not be shown.
   */
  void presentError(String message);
}
