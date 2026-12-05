package interface_adapter.search;

import java.util.List;
import java.util.stream.Collectors;
import use_case.search.SearchOutputBoundary;
import use_case.search.SearchOutputData;
import use_case.search.SearchResult;

/** Formats search output into search view model state. */
public final class SearchPresenter implements SearchOutputBoundary {
  private final SearchViewModel searchViewModel;

  /** Creates a search presenter. */
  public SearchPresenter(SearchViewModel searchViewModel) {
    this.searchViewModel = searchViewModel;
  }

  @Override
  public void present(SearchOutputData outputData) {
    List<SearchRow> rows = outputData.getResults().stream()
        .map(SearchPresenter::toRow)
        .collect(Collectors.toList());
    searchViewModel.setState(new SearchState(rows, outputData.getMessage()));
  }

  @Override
  public void presentError(String message) {
    searchViewModel.setState(new SearchState(List.of(), message));
  }

  private static SearchRow toRow(SearchResult result) {
    return new SearchRow(
        result.getRsn(),
        result.getDisplayName(),
        result.getAddress(),
        result.getWard(),
        result.getWardName(),
        result.getLatestScore(),
        result.getEvaluationYear(),
        result.getEvaluationCount());
  }
}
