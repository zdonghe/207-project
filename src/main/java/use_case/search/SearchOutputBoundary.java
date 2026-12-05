package use_case.search;

/** Output boundary for the search use case. */
public interface SearchOutputBoundary {
  /** Presents successful search results. */
  void present(SearchOutputData outputData);

  /** Presents a search error. */
  void presentError(String message);
}
