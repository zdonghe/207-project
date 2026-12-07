package use_case.view_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import entity.Evaluation;
import entity.EvaluationItem;
import entity.Severity;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

class HistoryInteractorTest {
  private FakeDataSource dataSource;
  private FakeLookup lookup;
  private RecordingPresenter presenter;
  private HistoryInteractor interactor;

  @BeforeEach
  void setUp() {
    dataSource = new FakeDataSource();
    presenter = new RecordingPresenter();
    lookup = new FakeLookup();
    interactor = new HistoryInteractor(dataSource, lookup, presenter);
  }

  // ---- failures ----

  @Test
  void blankOrMissingIdFailsWithoutLookingAnythingUp() {
    interactor.execute(new HistoryInputData(null));
    interactor.execute(new HistoryInputData("   "));
    interactor.execute(null);

    assertEquals(3, presenter.errors.size());
    for (String message : presenter.errors) {
      assertEquals(HistoryInteractor.NO_SELECTION_MESSAGE, message);
    }
    assertEquals(0, dataSource.lookups);
    assertNull(presenter.success);
  }

  @Test
  void unknownBuildingFails() {
    interactor.execute(new HistoryInputData("999"));

    assertEquals(List.of("No building found with ID 999."), presenter.errors);
    assertNull(presenter.success);
  }

  @Test
  void unavailableDataFails() {
    dataSource.unavailable = true;

    interactor.execute(new HistoryInputData("100"));

    assertEquals(List.of(HistoryInteractor.DATA_UNAVAILABLE_MESSAGE), presenter.errors);
    assertNull(presenter.success);
  }

  @Test
  void missingSearchResultFails() {
    dataSource.nullResult = true;

    interactor.execute(new HistoryInputData("100"));

    assertEquals(List.of(HistoryInteractor.DATA_UNAVAILABLE_MESSAGE), presenter.errors);
  }

  // ---- success ----

  @Test
  void onlyTheBuildingWithTheExactIdIsShown() {
    dataSource.add(building("1000"));
    dataSource.add(building("100"));

    interactor.execute(new HistoryInputData("100"));

    assertEquals("100", presenter.success.getProfile().getRsn());
  }

  @Test
  void looseMatchesWithoutTheExactIdAreNotShown() {
    dataSource.add(building("1000"));

    interactor.execute(new HistoryInputData("100"));

    assertEquals(List.of("No building found with ID 100."), presenter.errors);
  }

  @Test
  void saysTheSampleIsOfflineWhenTheBuildingIsNotInTheCachedData() {
    dataSource.fromCache = true;

    interactor.execute(new HistoryInputData("999"));

    assertEquals(
        List.of("No building found with ID 999." + HistoryInteractor.OFFLINE_SUFFIX),
        presenter.errors);
  }

  @Test
  void cacheStatusIsPassedAlong() {
    dataSource.add(building("100"));
    dataSource.fromCache = true;

    interactor.execute(new HistoryInputData("100"));

    assertTrue(presenter.success.isFromCache());
  }


  @Test
  void idIsTrimmedBeforeLookup() {
    dataSource.add(building("100"));

    interactor.execute(new HistoryInputData("  100 "));

    assertNotNull(presenter.success);
    assertTrue(presenter.errors.isEmpty());
  }

  @Test
  void profileIsCarriedThrough() {
    Building building = new Building(
        "100", " 1 Balliol St ", "12", "Toronto Centre", 1965, 20, 150, "PRIVATE", "",
        43.7, -79.4);
    dataSource.add(building);
    lookup.companies.put("100", "Acme Ltd");

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData.Profile profile = presenter.success.getProfile();
    assertEquals("100", profile.getRsn());
    assertEquals("1 Balliol St - Ward 12", profile.getDisplayName());
    assertEquals("1 Balliol St", profile.getAddress());
    assertEquals("12", profile.getWard());
    assertEquals("Toronto Centre", profile.getWardName());
    assertEquals(Integer.valueOf(1965), profile.getYearBuilt());
    assertEquals(Integer.valueOf(20), profile.getStoreys());
    assertEquals(Integer.valueOf(150), profile.getUnits());
    assertEquals("PRIVATE", profile.getPropertyType());
    assertEquals("Acme Ltd", profile.getManagementCompany());
  }

  @Test
  void buildingWithoutEvaluationsHasAnEmptyHistory() {
    dataSource.add(building("100"));

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData output = presenter.success;
    assertTrue(output.getHistory().isEmpty());
    assertTrue(output.getLatest().isEmpty());
    assertTrue(output.getPrevious().isEmpty());
    assertTrue(output.getScoreDelta().isEmpty());
    assertTrue(output.getDeficiencies().isEmpty());
    assertTrue(output.getCategories().isEmpty());
    assertTrue(output.getChanges().isEmpty());
  }

  @Test
  void singleEvaluationHasNothingToCompareWith() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 70,
        item("Pest Control", "Safety", 1), item("Lobby", "Common areas", 3)));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData output = presenter.success;
    assertEquals(1, output.getHistory().size());
    assertEquals(2024, output.getLatest().get().getYear());
    assertTrue(output.getPrevious().isEmpty());
    assertTrue(output.getScoreDelta().isEmpty());
    assertTrue(output.getChanges().isEmpty());
    assertEquals(1, output.getLatest().get().getDeficiencyCount());
    assertEquals(1, output.getDeficiencies().size());
    assertEquals("Pest Control", output.getDeficiencies().get(0).getName());
  }

  @Test
  void historyRunsOldestToNewestAndLatestIsComparedWithThePreviousOne() {
    Building building = building("100");
    // Added out of order on purpose.
    building.addEvaluation(evaluation("100", 2025, LocalDate.of(2025, 6, 1), 78,
        item("Pest Control", "Safety", 3),
        item("Lobby", "Common areas", 1),
        item("Elevators", "Common areas", 2),
        item("New Item", "Safety", 2)));
    building.addEvaluation(evaluation("100", 2023, LocalDate.of(2023, 5, 1), 60,
        item("Pest Control", "Safety", 0),
        item("Lobby", "Common areas", 1),
        item("Elevators", "Common areas", 2)));
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 70,
        item("Pest Control", "Safety", 1),
        item("Lobby", "Common areas", 2),
        item("Elevators", "Common areas", 2)));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData output = presenter.success;
    assertEquals(List.of(2023, 2024, 2025), years(output));
    assertEquals(2025, output.getLatest().get().getYear());
    assertEquals(2024, output.getPrevious().get().getYear());
    assertEquals(Integer.valueOf(8), output.getScoreDelta().get());

    // Changes are against 2024: Pest Control 1 -> 3 and Lobby 2 -> 1. Elevators did not change
    // and "New Item" is not in the previous evaluation, so neither is listed.
    List<HistoryOutputData.ChangeRow> changes = output.getChanges();
    assertEquals(2, changes.size());
    assertEquals("Pest Control", changes.get(0).getItemName());
    assertEquals(1, changes.get(0).getPreviousScore());
    assertEquals(3, changes.get(0).getCurrentScore());
    assertEquals(2, changes.get(0).getDelta());
    assertEquals("Lobby", changes.get(1).getItemName());
    assertEquals(-1, changes.get(1).getDelta());

    // Deficiencies describe the latest evaluation only.
    assertEquals(1, output.getDeficiencies().size());
    assertEquals("Lobby", output.getDeficiencies().get(0).getName());
  }

  @Test
  void evaluationsInTheSameYearAreOrderedByCompletionDate() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 3, 5), 55));
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 1, 10), 50));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData output = presenter.success;
    assertEquals(Integer.valueOf(55), output.getLatest().get().getCurrentScore());
    assertEquals(Integer.valueOf(50), output.getPrevious().get().getCurrentScore());
    assertEquals(Integer.valueOf(5), output.getScoreDelta().get());
  }

  @Test
  void missingCurrentScoreLeavesTheScoreDeltaEmpty() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 70));
    building.addEvaluation(evaluation("100", 2025, LocalDate.of(2025, 5, 1), null));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData output = presenter.success;
    assertTrue(output.getPrevious().isPresent());
    assertTrue(output.getScoreDelta().isEmpty());
  }

  @Test
  void deficienciesAreListedWorstFirstThenByName() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 50,
        item("B Item", "X", 1),
        item("A Item", "X", 1),
        item("Z Item", "Y", 0),
        item("Fine", "Y", 3),
        item("Not Applicable", "Y", null)));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    List<HistoryOutputData.ItemRow> deficiencies = presenter.success.getDeficiencies();
    assertEquals(3, deficiencies.size());
    assertEquals("Z Item", deficiencies.get(0).getName());
    assertEquals(Severity.HIGH, deficiencies.get(0).getSeverity());
    assertEquals("", deficiencies.get(0).getDescription());
    assertEquals("A Item", deficiencies.get(1).getName());
    assertEquals("B Item", deficiencies.get(2).getName());
    assertEquals(Severity.MEDIUM, deficiencies.get(2).getSeverity());
  }

  @Test
  void itemsAreGroupedByCategoryInOrderOfAppearance() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 50,
        item("a", "Safety", 3),
        item("b", "Common areas", 2),
        item("c", "Safety", 1),
        item("d", "", null)));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    List<HistoryOutputData.CategoryRow> categories = presenter.success.getCategories();
    assertEquals(3, categories.size());
    assertEquals("Safety", categories.get(0).getCategory());
    assertEquals(2, categories.get(0).getItems().size());
    assertEquals("a", categories.get(0).getItems().get(0).getName());
    assertEquals("c", categories.get(0).getItems().get(1).getName());
    assertEquals("Common areas", categories.get(1).getCategory());
    assertEquals(HistoryInteractor.OTHER_CATEGORY, categories.get(2).getCategory());
    HistoryOutputData.ItemRow notApplicable = categories.get(2).getItems().get(0);
    assertNull(notApplicable.getScore());
    assertEquals(Severity.UNKNOWN, notApplicable.getSeverity());
  }

  @Test
  void itemDescriptionsAreCarriedThrough() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 50,
        new EvaluationItem("a", "Safety", 0, 1.0, "a description")));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    assertEquals("a description",
        presenter.success.getDeficiencies().get(0).getDescription());
    assertEquals("a description",
        presenter.success.getCategories().get(0).getItems().get(0).getDescription());
  }

  @Test
  void historyRowsCarryScoresDatesAndDeficiencyCounts() {
    Building building = building("100");
    building.addEvaluation(new Evaluation("100", 2024, null, 70, 40, 30, List.of(
        item("a", "X", 0), item("b", "X", 3))));
    dataSource.add(building);

    interactor.execute(new HistoryInputData("100"));

    HistoryOutputData.EvaluationRow row = presenter.success.getHistory().get(0);
    assertEquals(2024, row.getYear());
    assertNull(row.getCompletedOn());
    assertEquals(Integer.valueOf(70), row.getCurrentScore());
    assertEquals(Integer.valueOf(40), row.getProactiveScore());
    assertEquals(Integer.valueOf(30), row.getReactiveScore());
    assertEquals(1, row.getDeficiencyCount());
    assertFalse(presenter.success.getLatest().isEmpty());
  }

  @Test
  void managementCompanyComesFromTheRegistrationRecords() {
    dataSource.add(building("100"));
    lookup.companies.put("100", "Balliol Management Inc.");

    interactor.execute(new HistoryInputData("100"));

    assertEquals("Balliol Management Inc.", presenter.success.getProfile().getManagementCompany());
    assertEquals(List.of("100"), lookup.requested);
  }

  @Test
  void aCompanyAlreadyOnTheBuildingIsUsedWithoutALookup() {
    dataSource.add(new Building(
        "100", "1 Test St", "10", "Test Ward", 1970, 10, 80, "PRIVATE", "Own Co", null, null));
    lookup.companies.put("100", "Registration Co");

    interactor.execute(new HistoryInputData("100"));

    assertEquals("Own Co", presenter.success.getProfile().getManagementCompany());
    assertTrue(lookup.requested.isEmpty());
  }

  @Test
  void noRegisteredCompanyIsEmptyButNotUnavailable() {
    dataSource.add(building("100"));

    interactor.execute(new HistoryInputData("100"));

    assertEquals("", presenter.success.getProfile().getManagementCompany());
  }

  @Test
  void unavailableRegistrationDataStillShowsTheHistory() {
    Building building = building("100");
    building.addEvaluation(evaluation("100", 2024, LocalDate.of(2024, 5, 1), 70));
    dataSource.add(building);
    lookup.unavailable = true;

    interactor.execute(new HistoryInputData("100"));

    assertTrue(presenter.errors.isEmpty());
    assertEquals("", presenter.success.getProfile().getManagementCompany());
    assertEquals(1, presenter.success.getHistory().size());
  }

  // ---- helpers ----

  private static List<Integer> years(HistoryOutputData output) {
    List<Integer> years = new ArrayList<>();
    for (HistoryOutputData.EvaluationRow row : output.getHistory()) {
      years.add(row.getYear());
    }
    return years;
  }

  private static Building building(String rsn) {
    // Like buildings mapped from the evaluation dataset, this one has no management company.
    return new Building(rsn, "1 Test St", "10", "Test Ward", 1970, 10, 80, "PRIVATE", "",
        null, null);
  }

  private static EvaluationItem item(String name, String category, Integer score) {
    return new EvaluationItem(name, category, score, 1.0, "");
  }

  private static Evaluation evaluation(
      String rsn, int year, LocalDate completedOn, Integer score, EvaluationItem... items) {
    return new Evaluation(rsn, year, completedOn, score, null, null, List.of(items));
  }

  private static final class FakeLookup implements ManagementCompanyLookup {
    private final Map<String, String> companies = new HashMap<>();
    private final List<String> requested = new ArrayList<>();
    private boolean unavailable;

    @Override
    public Optional<String> findManagementCompany(String rsn) {
      requested.add(rsn);
      if (unavailable) {
        throw new BuildingDataAccessException("registration offline");
      }
      return Optional.ofNullable(companies.get(rsn));
    }
  }

  /** Like the real source, returns every loosely matching building, not only the exact ID. */
  private static final class FakeDataSource implements BuildingDataSource {
    private final List<Building> buildings = new ArrayList<>();
    private boolean unavailable;
    private boolean nullResult;
    private boolean fromCache;
    private int lookups;

    void add(Building building) {
      buildings.add(building);
    }

    @Override
    public BuildingSearchResult search(String query) {
      lookups++;
      if (unavailable) {
        throw new BuildingDataAccessException("offline");
      }
      return nullResult ? null : new BuildingSearchResult(buildings, fromCache);
    }
  }

  private static final class RecordingPresenter implements HistoryOutputBoundary {
    private HistoryOutputData success;
    private final List<String> errors = new ArrayList<>();

    @Override
    public void present(HistoryOutputData outputData) {
      success = outputData;
    }

    @Override
    public void presentError(String message) {
      errors.add(message);
    }
  }
}
