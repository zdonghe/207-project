package data_access;

import entity.Building;
import entity.Evaluation;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Temporary in-memory building source for the first runnable search screen. */
public final class InMemoryBuildingDataSource implements BuildingDataSource {
  private final List<Building> buildings = createBuildings();

  @Override
  public BuildingSearchResult search(String query) {
    String needle = query.trim().toUpperCase(Locale.ROOT);
    List<Building> matches = buildings.stream()
        .filter(building -> building.getRsn().equals(query.trim())
            || building.getAddress().toUpperCase(Locale.ROOT).contains(needle)
            || building.getWard().toUpperCase(Locale.ROOT).contains(needle)
            || building.getWardName().toUpperCase(Locale.ROOT).contains(needle))
        .collect(Collectors.toList());
    return new BuildingSearchResult(matches, true);
  }

  private static List<Building> createBuildings() {
    Building first = createBuilding(
        "4153770", "44 BALLIOL ST", "12", "Toronto-St. Paul's", 1960, 15, 200, 2023, 78);
    first.addEvaluation(evaluation("4153770", 2025, 88));

    Building second = createBuilding(
        "4244920", "118 BALLIOL ST", "12", "Toronto-St. Paul's", 1975, 20, 250, 2025, 95);
    Building third = createBuilding(
        "4153772", "200 BALLIOL ST", "12", "Toronto-St. Paul's", 1968, 23, 366, 2026, 89);
    Building fourth = createBuilding(
        "4153000", "10 YONGE ST", "13", "Toronto Centre", 1980, 25, 300, 2024, 75);
    Building fifth = createBuilding(
        "4153771", "221 BALLIOL ST", "12", "Toronto-St. Paul's", 1968, 17, 272, 2026, 90);

    return List.of(first, second, third, fourth, fifth);
  }

  private static Building createBuilding(
      String rsn,
      String address,
      String ward,
      String wardName,
      int yearBuilt,
      int storeys,
      int units,
      int evaluationYear,
      int score) {
    Building building = new Building(
        rsn, address, ward, wardName, yearBuilt, storeys, units, "PRIVATE",
        "Sample Management", 43.7, -79.4);
    building.addEvaluation(evaluation(rsn, evaluationYear, score));
    return building;
  }

  private static Evaluation evaluation(String rsn, int year, int score) {
    return new Evaluation(rsn, year, LocalDate.of(year, 6, 1), score, score, 0, List.of());
  }
}
