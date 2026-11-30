package use_case.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Tests the search use case through fake data sources and a capturing presenter. */
class SearchInteractorTest {

  @Test
  void blankQueryPresentsErrorWithoutSearching() {
    FakeDataSource source = new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70)));
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(source, presenter);

    interactor.execute(new SearchInputData("  "));

    assertNull(presenter.output);
    assertNotNull(presenter.error);
    assertTrue(presenter.error.contains("Enter an address"));
    assertEquals(0, source.searchCalls);
  }

  @Test
  void nullInputPresentsError() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70))),
        presenter);

    interactor.execute(null);

    assertNull(presenter.output);
    assertNotNull(presenter.error);
    assertTrue(presenter.error.contains("Enter an address"));
  }

  @Test
  void searchReturnsRankedMatches() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(
            building("4153770", "44 BALLIOL ST", 2024, 81),
            building("4244920", "118 BALLIOL ST", 2025, 99),
            building("4153000", "10 YONGE ST", 2025, 75))),
        presenter);

    interactor.execute(new SearchInputData("BALLIOL"));

    assertNotNull(presenter.output);
    assertEquals(2, presenter.output.getResults().size());
    assertEquals("4244920", presenter.output.getResults().get(0).getRsn());
    assertEquals(99, presenter.output.getResults().get(0).getLatestScore().intValue());
    assertEquals(2025, presenter.output.getResults().get(0).getEvaluationYear().intValue());
  }

  @Test
  void exactBuildingIdRanksFirst() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(
            building("4153770", "44 BALLIOL ST", 2024, 81),
            building("4153771", "44 BALLIOL ST", 2025, 90))),
        presenter);

    interactor.execute(new SearchInputData("4153770"));

    assertNotNull(presenter.output);
    assertEquals("4153770", presenter.output.getResults().get(0).getRsn());
  }

  @Test
  void exactBuildingIdRanksFirstAmongMultipleResults() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new AllBuildingsDataSource(List.of(
            building("1", "1 FIRST ST", 2024, 70),
            building("4153770", "44 BALLIOL ST", 2026, 81),
            building("2", "2 SECOND ST", 2024, 80))),
        presenter);

    interactor.execute(new SearchInputData("4153770"));

    assertNotNull(presenter.output);
    assertEquals("4153770", presenter.output.getResults().get(0).getRsn());
  }

  @Test
  void addressPrefixWardAndUnrelatedResultsAreRankedInOrder() {
    CapturingPresenter presenter = new CapturingPresenter();
    Building prefix = buildingWithWard("1", "12 KING ST", "12", "Toronto-St. Paul's", 2024, 70);
    Building ward = buildingWithWard("2", "44 KING ST", "12", "Toronto-St. Paul's", 2024, 80);
    Building unrelated = buildingWithWard("3", "99 QUEEN ST", "99", "Etobicoke", 2024, 90);
    SearchInteractor interactor = new SearchInteractor(
        new AllBuildingsDataSource(List.of(unrelated, ward, prefix)),
        presenter);

    interactor.execute(new SearchInputData("12"));

    assertNotNull(presenter.output);
    List<String> rsns = presenter.output.getResults().stream()
        .map(SearchResult::getRsn)
        .collect(Collectors.toList());
    assertEquals(List.of("1", "2", "3"), rsns);
  }

  @Test
  void wardNumberMatchIsFound() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(
            building("1", "1 FIRST ST", 2024, 70),
            building("2", "2 SECOND ST", 2024, 80))),
        presenter);

    interactor.execute(new SearchInputData("12"));

    assertNotNull(presenter.output);
    assertEquals(2, presenter.output.getResults().size());
  }

  @Test
  void wardNameMatchIsFound() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(
            building("1", "1 FIRST ST", 2024, 70),
            building("2", "2 SECOND ST", 2024, 80))),
        presenter);

    interactor.execute(new SearchInputData("Toronto-St. Paul's"));

    assertNotNull(presenter.output);
    assertEquals(2, presenter.output.getResults().size());
  }

  @Test
  void emptyResultPresentsHelpfulMessage() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70))),
        presenter);

    interactor.execute(new SearchInputData("MARS"));

    assertNotNull(presenter.output);
    assertTrue(presenter.output.getResults().isEmpty());
    assertTrue(presenter.output.getMessage().contains("No buildings matched"));
  }

  @Test
  void queryAtLimitIsAccepted() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70))),
        presenter);

    interactor.execute(new SearchInputData("a".repeat(120)));

    assertNotNull(presenter.output);
    assertNull(presenter.error);
    assertTrue(presenter.output.getResults().isEmpty());
  }

  @Test
  void tooLongQueryPresentsError() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70))),
        presenter);

    interactor.execute(new SearchInputData("a".repeat(121)));

    assertNull(presenter.output);
    assertNotNull(presenter.error);
    assertTrue(presenter.error.contains("too long"));
  }

  @Test
  void dataSourceFailureIsPresentedAsError() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(
            List.of(), new BuildingDataAccessException("cache unavailable")),
        presenter);

    interactor.execute(new SearchInputData("BALLIOL"));

    assertNull(presenter.output);
    assertNotNull(presenter.error);
    assertTrue(presenter.error.contains("Could not load building data"));
  }

  @Test
  void nullDataSourceResultIsPresentedAsError() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(new NullDataSource(), presenter);

    interactor.execute(new SearchInputData("BALLIOL"));

    assertNull(presenter.output);
    assertNotNull(presenter.error);
    assertTrue(presenter.error.contains("Could not load building data"));
  }

  @Test
  void latestEvaluationIsUsed() {
    CapturingPresenter presenter = new CapturingPresenter();
    Building building = building("1", "1 FIRST ST", 2023, 80);
    building.addEvaluation(new Evaluation(
        "1", 2025, LocalDate.of(2025, 6, 1), 95, 95, 0, List.of()));
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building)),
        presenter);

    interactor.execute(new SearchInputData("1 FIRST"));

    assertNotNull(presenter.output);
    SearchResult result = presenter.output.getResults().get(0);
    assertEquals(95, result.getLatestScore().intValue());
    assertEquals(2025, result.getEvaluationYear().intValue());
    assertEquals(2, result.getEvaluationCount());
  }

  @Test
  void buildingWithoutEvaluationHasNoScoreOrYear() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(buildingWithoutEvaluations("1", "1 FIRST ST"))),
        presenter);

    interactor.execute(new SearchInputData("1 FIRST"));

    assertNotNull(presenter.output);
    SearchResult result = presenter.output.getResults().get(0);
    assertNull(result.getLatestScore());
    assertNull(result.getEvaluationYear());
    assertEquals(0, result.getEvaluationCount());
  }

  @Test
  void truncatedResultsIncludeWarning() {
    CapturingPresenter presenter = new CapturingPresenter();
    BuildingDataSource source = query -> new BuildingSearchResult(
        List.of(building("1", "1 FIRST ST", 2024, 70)), false, true);
    SearchInteractor interactor = new SearchInteractor(source, presenter);

    interactor.execute(new SearchInputData("1 FIRST"));

    assertNotNull(presenter.output);
    assertTrue(presenter.output.getMessage().contains("Showing partial results"));
  }

  @Test
  void cachedResultsIncludeWarning() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70)), true),
        presenter);

    interactor.execute(new SearchInputData("1 FIRST"));

    assertNotNull(presenter.output);
    assertEquals(1, presenter.output.getResults().size());
    assertTrue(presenter.output.getMessage().contains(
        "Showing the offline BALLIOL sample; results may be out of date."));
  }

  @Test
  void liveResultsDoNotIncludeCachedWarning() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(building("1", "1 FIRST ST", 2024, 70)), false),
        presenter);

    interactor.execute(new SearchInputData("1 FIRST"));

    assertNotNull(presenter.output);
    assertFalse(presenter.output.getMessage().contains("Showing the offline BALLIOL sample"));
  }

  @Test
  void cachedEmptyResultsIncludeWarningAndNoMatchMessage() {
    CapturingPresenter presenter = new CapturingPresenter();
    SearchInteractor interactor = new SearchInteractor(
        new FakeDataSource(List.of(), true),
        presenter);

    interactor.execute(new SearchInputData("MARS"));

    assertNotNull(presenter.output);
    assertTrue(presenter.output.getResults().isEmpty());
    String message = presenter.output.getMessage();
    assertTrue(message.startsWith(
        "Showing the offline BALLIOL sample; results may be out of date. "));
    assertTrue(message.contains("No buildings matched"));
  }

  private static Building building(String rsn, String address, int year, int score) {
    return buildingWithWard(
        rsn, address, "12", "Toronto-St. Paul's", year, score);
  }

  private static Building buildingWithWard(
      String rsn, String address, String ward, String wardName, int year, int score) {
    Building building = new Building(
        rsn, address, ward, wardName, 1960, 10, 100, "PRIVATE",
        "Test Management", 43.7, -79.4);
    building.addEvaluation(new Evaluation(
        rsn, year, LocalDate.of(year, 6, 1), score, score, 0, List.of()));
    return building;
  }

  private static Building buildingWithoutEvaluations(String rsn, String address) {
    return new Building(
        rsn, address, "12", "Toronto-St. Paul's", 1960, 10, 100, "PRIVATE",
        "Test Management", 43.7, -79.4);
  }

  private static final class CapturingPresenter implements SearchOutputBoundary {
    private SearchOutputData output;
    private String error;

    @Override
    public void present(SearchOutputData outputData) {
      output = outputData;
    }

    @Override
    public void presentError(String message) {
      error = message;
    }
  }

  private static final class FakeDataSource implements BuildingDataSource {
    private final List<Building> buildings;
    private final BuildingDataAccessException failure;
    private final boolean fromCache;
    private int searchCalls;

    FakeDataSource(List<Building> buildings) {
      this(buildings, null, false);
    }

    FakeDataSource(List<Building> buildings, BuildingDataAccessException failure) {
      this(buildings, failure, false);
    }

    FakeDataSource(List<Building> buildings, boolean fromCache) {
      this(buildings, null, fromCache);
    }

    private FakeDataSource(
        List<Building> buildings, BuildingDataAccessException failure, boolean fromCache) {
      this.buildings = buildings;
      this.failure = failure;
      this.fromCache = fromCache;
    }

    @Override
    public BuildingSearchResult search(String query) {
      searchCalls++;
      if (failure != null) {
        throw failure;
      }
      String needle = query.trim().toUpperCase(Locale.ROOT);
      List<Building> matches = buildings.stream()
          .filter(building -> building.getRsn().equals(query.trim())
              || building.getAddress().toUpperCase(Locale.ROOT).contains(needle)
              || building.getWard().toUpperCase(Locale.ROOT).contains(needle)
              || building.getWardName().toUpperCase(Locale.ROOT).contains(needle))
          .collect(Collectors.toList());
      return new BuildingSearchResult(matches, fromCache);
    }
  }

  private static final class AllBuildingsDataSource implements BuildingDataSource {
    private final List<Building> buildings;

    AllBuildingsDataSource(List<Building> buildings) {
      this.buildings = buildings;
    }

    @Override
    public BuildingSearchResult search(String query) {
      return new BuildingSearchResult(buildings, false);
    }
  }

  private static final class NullDataSource implements BuildingDataSource {
    @Override
    public BuildingSearchResult search(String query) {
      return null;
    }
  }
}
