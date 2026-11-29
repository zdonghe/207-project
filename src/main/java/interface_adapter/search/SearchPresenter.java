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
    searchViewModel.setRows(outputData.getResults().stream()
        .map(SearchPresenter::toRow)
        .collect(Collectors.toList()));
    searchViewModel.setMessage(outputData.getMessage());
  }

  @Override
  public void presentError(String message) {
    searchViewModel.setRows(List.of());
    searchViewModel.setMessage(message);
  }

  private static SearchRow toRow(SearchResult result) {
    return new SearchRow(
        result.getRsn(),
        result.getAddress(),
        result.getWard(),
        result.getWardName(),
        result.getLatestScore(),
        result.getEvaluationYear());
  }
}
