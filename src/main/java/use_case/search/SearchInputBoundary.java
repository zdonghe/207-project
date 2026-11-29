package use_case.search;

/** Input boundary for the search use case. */
public interface SearchInputBoundary {
  /** Runs the search use case. */
  void execute(SearchInputData inputData);
}
