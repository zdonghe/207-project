package use_case.search;

import entity.Building;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Applies the search use case over a building data source. */
public final class SearchInteractor implements SearchInputBoundary {
  private static final int QUERY_LENGTH_LIMIT = 120;

  private final BuildingDataSource buildingDataSource;
  private final SearchOutputBoundary searchOutputBoundary;

  /** Creates a search interactor. */
  public SearchInteractor(
      BuildingDataSource buildingDataSource, SearchOutputBoundary searchOutputBoundary) {
    this.buildingDataSource = buildingDataSource;
    this.searchOutputBoundary = searchOutputBoundary;
  }

  @Override
  public void execute(SearchInputData inputData) {
    String query = inputData == null ? "" : inputData.getQuery().trim();
    if (query.isBlank()) {
      searchOutputBoundary.presentError("Enter an address, ward, or building ID.");
      return;
    }
    if (query.length() > QUERY_LENGTH_LIMIT) {
      searchOutputBoundary.presentError(
          "The search term is too long. Use an address, ward, or building ID.");
      return;
    }

    BuildingSearchResult searchResult;
    try {
      searchResult = buildingDataSource.search(query);
    } catch (BuildingDataAccessException ex) {
      searchOutputBoundary.presentError(
          "Could not load building data. Check the local cache or try again.");
      return;
    }

    if (searchResult == null) {
      searchOutputBoundary.presentError(
          "Could not load building data. Check the local cache or try again.");
      return;
    }

    List<Building> buildings = searchResult.getBuildings();
    List<SearchResult> results = buildings.stream()
        .map(SearchResult::from)
        .sorted(Comparator.comparingInt(
                (SearchResult result) -> BuildingMatcher.rank(result, query))
            .thenComparing(SearchResult::getDisplayName, String.CASE_INSENSITIVE_ORDER))
        .collect(Collectors.toList());
    String message = buildMessage(query, results.size());
    if (searchResult.isTruncated()) {
      message = "Showing partial results. Narrow the search. " + message;
    }
    if (searchResult.isFromCache()) {
      message = "Showing the offline BALLIOL sample; results may be out of date. " + message;
    }
    searchOutputBoundary.present(new SearchOutputData(results, message));
  }

  private static String buildMessage(String query, int count) {
    if (count == 0) {
      return "No buildings matched \"" + query + "\". Try a shorter search term.";
    }
    return "Found " + count + " building(s) matching \"" + query + "\".";
  }
}
