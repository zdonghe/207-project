package interface_adapter.compare;

import use_case.compare.CompareOutputData;

/** Immutable observable state for the comparison view. */
public final class CompareState {
  private final CompareOutputData comparison;
  private final String message;
  private final boolean error;

  /** Creates a comparison state. */
  public CompareState(CompareOutputData comparison, String message, boolean error) {
    this.comparison = comparison;
    this.message = message == null ? "" : message;
    this.error = error;
  }

  public CompareOutputData getComparison() {
    return comparison;
  }

  public String getMessage() {
    return message;
  }

  /**Returns whether the comparison resulted in an error. */
  public boolean hasError() {
    return error;
  }
}
