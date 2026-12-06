package interface_adapter.compare;

import use_case.compare.CompareInputBoundary;
import use_case.compare.CompareInputData;

/** Receives a comparison request from a future detail/selection view. */
public final class CompareController {
  private final CompareInputBoundary inputBoundary;

  /** Creates the controller. */
  public CompareController(CompareInputBoundary inputBoundary) {
    this.inputBoundary = inputBoundary;
  }

  /** Requests a comparison using the two selected building RSNs. */
  public void compare(String firstRsn, String secondRsn) {
    inputBoundary.execute(new CompareInputData(firstRsn, secondRsn));
  }
}
