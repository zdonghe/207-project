package use_case.search;

import entity.Building;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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
    } catch (RuntimeException ex) {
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
    if (buildings == null) {
      searchOutputBoundary.presentError(
          "Could not load building data. Check the local cache or try again.");
      return;
    }

    List<SearchResult> results = buildings.stream()
        .map(SearchResult::from)
        .sorted(Comparator.comparingInt((SearchResult result) -> rank(result, query))
            .thenComparing(SearchResult::getDisplayName, String.CASE_INSENSITIVE_ORDER))
        .collect(Collectors.toList());
    String message = buildMessage(query, results.size());
    if (searchResult.isFromCache()) {
      message += " Showing cached data; results may be out of date.";
    }
    searchOutputBoundary.present(new SearchOutputData(results, message));
  }

  private static int rank(SearchResult result, String query) {
    final String needle = query.toUpperCase(Locale.ROOT);
    final String resultRsn = result.getRsn().toUpperCase(Locale.ROOT);
    final String address = result.getAddress().toUpperCase(Locale.ROOT);
    final String ward = result.getWard().toUpperCase(Locale.ROOT);
    final String wardName = result.getWardName().toUpperCase(Locale.ROOT);
    if (resultRsn.equals(needle)) {
      return 0;
    }
    if (address.startsWith(needle)) {
      return 1;
    }
    if (address.contains(needle)) {
      return 2;
    }
    if (ward.equals(needle)) {
      return 3;
    }
    if (wardName.contains(needle)) {
      return 4;
    }
    return 5;
  }

  private static String buildMessage(String query, int count) {
    if (count == 0) {
      return "No buildings matched \"" + query + "\". Try a shorter search term.";
    }
    return "Found " + count + " building(s) matching \"" + query + "\".";
  }
}
