package use_case.view_history;

import entity.Building;
import entity.Evaluation;
import entity.EvaluationChange;
import entity.EvaluationItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/**
 * Use case: view a building's evaluation history.
 *
 * <p>Looks the building up through the search data source by its ID, orders its evaluations from
 * oldest to newest, picks out the latest one and what changed since the previous one, and hands
 * the result to the presenter. The management company comes from the registration records.
 */
public final class HistoryInteractor implements HistoryInputBoundary {
  /** Shown when the request has no building ID. */
  public static final String NO_SELECTION_MESSAGE =
      "Enter a building ID to view its evaluation history.";

  /** Shown when the building data could not be read. */
  public static final String DATA_UNAVAILABLE_MESSAGE =
      "Could not load building data. Check the local cache or try again.";

  /** Added to the not-found message when only the offline sample was searched. */
  public static final String OFFLINE_SUFFIX =
      " Live building data is unavailable; only the bundled sample buildings are available.";

  /** Category label used for items that have no category. */
  public static final String OTHER_CATEGORY = "Other";

  private final BuildingDataSource dataSource;
  private final ManagementCompanyLookup managementLookup;
  private final HistoryOutputBoundary presenter;

  /** Creates the interactor. */
  public HistoryInteractor(
      BuildingDataSource dataSource,
      ManagementCompanyLookup managementLookup,
      HistoryOutputBoundary presenter) {
    this.dataSource = dataSource;
    this.managementLookup = managementLookup;
    this.presenter = presenter;
  }

  @Override
  public void execute(HistoryInputData inputData) {
    String rsn = inputData == null || inputData.getRsn() == null ? "" : inputData.getRsn().trim();
    if (rsn.isEmpty()) {
      presenter.presentError(NO_SELECTION_MESSAGE);
      return;
    }

    BuildingSearchResult searchResult;
    try {
      searchResult = dataSource.search(rsn);
    } catch (BuildingDataAccessException e) {
      presenter.presentError(DATA_UNAVAILABLE_MESSAGE);
      return;
    }
    if (searchResult == null) {
      presenter.presentError(DATA_UNAVAILABLE_MESSAGE);
      return;
    }

    Optional<Building> building = searchResult.getBuildings().stream()
        .filter(candidate -> candidate.getRsn().equalsIgnoreCase(rsn))
        .findFirst();
    if (building.isEmpty()) {
      String message = "No building found with ID " + rsn + ".";
      presenter.presentError(searchResult.isFromCache() ? message + OFFLINE_SUFFIX : message);
      return;
    }
    presenter.present(buildOutput(building.get(), searchResult.isFromCache()));
  }

  private HistoryOutputData buildOutput(Building building, boolean fromCache) {
    List<Evaluation> history = building.getEvaluationHistory();
    List<HistoryOutputData.EvaluationRow> historyRows = new ArrayList<>();
    for (Evaluation evaluation : history) {
      historyRows.add(toRow(evaluation));
    }
    String managementCompany = building.getManagementCompany();
    if (managementCompany.isBlank()) {
      try {
        managementCompany = managementLookup.findManagementCompany(building.getRsn()).orElse("");
      } catch (BuildingDataAccessException e) {
        // The history is still useful without it; the company is shown as not recorded.
      }
    }
    HistoryOutputData.Profile profile = toProfile(building, managementCompany);
    if (history.isEmpty()) {
      return new HistoryOutputData(
          profile, historyRows, null, null, null, List.of(), List.of(), List.of(), fromCache);
    }

    Evaluation latest = history.get(history.size() - 1);
    Evaluation previous = history.size() < 2 ? null : history.get(history.size() - 2);
    return new HistoryOutputData(
        profile,
        historyRows,
        toRow(latest),
        previous == null ? null : toRow(previous),
        scoreDelta(latest, previous),
        deficiencies(latest),
        categories(latest),
        changes(latest, previous),
        fromCache);
  }

  private static Integer scoreDelta(Evaluation latest, Evaluation previous) {
    if (previous == null) {
      return null;
    }
    Integer latestScore = latest.getCurrentScore();
    Integer previousScore = previous.getCurrentScore();
    if (latestScore == null || previousScore == null) {
      return null;
    }
    return latestScore - previousScore;
  }

  private static List<HistoryOutputData.ItemRow> deficiencies(Evaluation latest) {
    List<EvaluationItem> deficient = new ArrayList<>(latest.getDeficiencies());
    deficient.sort(
        Comparator.comparing(EvaluationItem::getScore).thenComparing(EvaluationItem::getName));
    List<HistoryOutputData.ItemRow> rows = new ArrayList<>();
    for (EvaluationItem item : deficient) {
      rows.add(toRow(item));
    }
    return rows;
  }

  private static List<HistoryOutputData.CategoryRow> categories(Evaluation latest) {
    Map<String, List<HistoryOutputData.ItemRow>> byCategory = new LinkedHashMap<>();
    for (EvaluationItem item : latest.getItems()) {
      String category = item.getCategory().isBlank() ? OTHER_CATEGORY : item.getCategory();
      byCategory.computeIfAbsent(category, key -> new ArrayList<>()).add(toRow(item));
    }
    List<HistoryOutputData.CategoryRow> rows = new ArrayList<>();
    for (Map.Entry<String, List<HistoryOutputData.ItemRow>> entry : byCategory.entrySet()) {
      rows.add(new HistoryOutputData.CategoryRow(entry.getKey(), entry.getValue()));
    }
    return rows;
  }

  private static List<HistoryOutputData.ChangeRow> changes(Evaluation latest, Evaluation previous) {
    List<HistoryOutputData.ChangeRow> rows = new ArrayList<>();
    for (EvaluationChange change : latest.getChangedItems(previous)) {
      rows.add(
          new HistoryOutputData.ChangeRow(
              change.getItemName(), change.getPreviousScore(), change.getCurrentScore()));
    }
    return rows;
  }

  private static HistoryOutputData.Profile toProfile(
      Building building, String managementCompany) {
    return new HistoryOutputData.Profile(
        building.getRsn(),
        building.getDisplayName(),
        building.getAddress(),
        building.getWard(),
        building.getWardName(),
        building.getYearBuilt(),
        building.getStoreys(),
        building.getUnits(),
        building.getPropertyType(),
        managementCompany);
  }

  private static HistoryOutputData.EvaluationRow toRow(Evaluation evaluation) {
    return new HistoryOutputData.EvaluationRow(
        evaluation.getYear(),
        evaluation.getCompletedOn(),
        evaluation.getCurrentScore(),
        evaluation.getProactiveScore(),
        evaluation.getReactiveScore(),
        evaluation.getDeficiencies().size());
  }

  private static HistoryOutputData.ItemRow toRow(EvaluationItem item) {
    return new HistoryOutputData.ItemRow(
        item.getName(),
        item.getCategory(),
        item.getScore(),
        item.getSeverity(),
        item.getDescription());
  }
}
