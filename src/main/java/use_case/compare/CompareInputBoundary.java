package use_case.compare;

/** Input boundary for the compare-two-buildings use case. */
public interface CompareInputBoundary {
  /** Compares the two selected buildings. */
  void execute(CompareInputData inputData);
}
