package use_case.compare;

/** Output boundary for the compare-two-buildings use case. */
public interface CompareOutputBoundary {
  /** Presents a completed comparison. */
  void present(CompareOutputData outputData);

  /** Presents a comparison error. */
  void presentError(String message);
}
