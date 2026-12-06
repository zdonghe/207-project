package interface_adapter.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import use_case.search.SearchOutputData;
import use_case.search.SearchResult;

/**
 * Tests the search presenter's view model updates.
 */
class SearchPresenterTest {

  @Test
  void presentMapsResultsAndMessage() {
    SearchViewModel viewModel = new SearchViewModel();
    SearchPresenter presenter = new SearchPresenter(viewModel);

    presenter.present(new SearchOutputData(List.of(searchResult()), "Found 1 building."));

    assertEquals(1, viewModel.getState().getRows().size());
    SearchRow row = viewModel.getState().getRows().get(0);
    assertEquals("4153770", row.getRsn());
    assertEquals("44 BALLIOL ST - Ward 12", row.getDisplayName());
    assertEquals("44 BALLIOL ST", row.getAddress());
    assertEquals("12", row.getWard());
    assertEquals("Toronto-St. Paul's", row.getWardName());
    assertEquals(81, row.getLatestScore().intValue());
    assertEquals(2024, row.getEvaluationYear().intValue());
    assertEquals(2, row.getEvaluationCount());
    assertEquals("Found 1 building.", viewModel.getState().getMessage());
  }

  @Test
  void presentErrorClearsRowsAndSetsMessage() {
    SearchViewModel viewModel = new SearchViewModel();
    SearchPresenter presenter = new SearchPresenter(viewModel);
    presenter.present(new SearchOutputData(List.of(searchResult()), "Found 1 building."));

    presenter.presentError("Enter an address, ward, or building ID.");

    assertTrue(viewModel.getState().getRows().isEmpty());
    assertEquals("Enter an address, ward, or building ID.", viewModel.getState().getMessage());
  }

  private static SearchResult searchResult() {
    return new SearchResult(
        "4153770",
        "44 BALLIOL ST - Ward 12",
        "44 BALLIOL ST",
        "12",
        "Toronto-St. Paul's",
        81,
        2024,
        2);
  }
}
