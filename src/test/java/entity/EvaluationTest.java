package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests evaluation deficiencies, comparisons, and summaries. */
class EvaluationTest {

  @Test
  void deficienciesAreItemsScoredZeroOrOne() {
    Evaluation evaluation = evaluation(
        2025,
        85,
        List.of(
            new EvaluationItem("Pest control log", "Health", 0, 1.0, ""),
            new EvaluationItem("Balcony guards", "Safety", 1, 1.0, ""),
            new EvaluationItem("Windows", "Building", 3, 1.0, ""),
            new EvaluationItem("Pools", "Amenities", null, 1.0, "")));

    assertEquals(2, evaluation.getDeficiencies().size());
  }

  @Test
  void getItemIsCaseInsensitiveAndKeepsNotApplicableItems() {
    Evaluation evaluation = evaluation(
        2025,
        85,
        List.of(
            new EvaluationItem("Pest control log", "Health", 0, 1.0, ""),
            new EvaluationItem("Pools", "Amenities", null, 1.0, "")));

    assertEquals(
        0,
        evaluation.getItem("PEST CONTROL LOG").orElseThrow().getScore().intValue());
    assertFalse(evaluation.getItem("Pools").orElseThrow().isApplicable());
    assertTrue(evaluation.getItem("Balcony guards").isEmpty());
  }

  @Test
  void itemsInCategoryReturnsEveryMatch() {
    Evaluation evaluation = evaluation(
        2025,
        85,
        List.of(
            new EvaluationItem("Pest control log", "Health", 1, 1.0, ""),
            new EvaluationItem("Maintenance log", "Health", 2, 1.0, ""),
            new EvaluationItem("Windows", "Building", 3, 1.0, "")));

    assertEquals(2, evaluation.getItemsInCategory("HEALTH").size());
    assertTrue(evaluation.getItemsInCategory("Safety").isEmpty());
  }

  @Test
  void improvementComparesCurrentScores() {
    Evaluation earlier = evaluation(2023, 70, List.of());
    Evaluation later = evaluation(2025, 85, List.of());

    assertTrue(later.isImprovementOver(earlier));
    assertFalse(earlier.isImprovementOver(later));
    assertFalse(later.isImprovementOver(later));
  }

  @Test
  void changedItemsReportRisesAndDeclines() {
    Evaluation earlier = evaluation(
        2023,
        70,
        List.of(
            new EvaluationItem("Pest control log", "Health", 1, 1.0, ""),
            new EvaluationItem("Balcony guards", "Safety", 3, 1.0, "")));
    Evaluation later = evaluation(
        2025,
        70,
        List.of(
            new EvaluationItem("Pest control log", "Health", 3, 1.0, ""),
            new EvaluationItem("Balcony guards", "Safety", 2, 1.0, "")));

    List<EvaluationChange> changes = later.getChangedItems(earlier);
    assertEquals(2, changes.size());
    assertTrue(changes.stream().anyMatch(EvaluationChange::isImprovement));
  }

  @Test
  void declinedItemReportsNegativeDelta() {
    Evaluation earlier = evaluation(
        2023,
        70,
        List.of(new EvaluationItem("Pest control log", "Health", 3, 1.0, "")));
    Evaluation later = evaluation(
        2025,
        60,
        List.of(new EvaluationItem("Pest control log", "Health", 1, 1.0, "")));

    List<EvaluationChange> changes = later.getChangedItems(earlier);
    assertEquals(1, changes.size());
    EvaluationChange change = changes.get(0);
    assertFalse(change.isImprovement());
    assertEquals(-2, change.getDelta());
  }

  @Test
  void changedItemsRejectsDifferentBuildings() {
    Evaluation earlier = new Evaluation(
        "111",
        2023,
        LocalDate.of(2023, 6, 1),
        70,
        70,
        0,
        List.of(new EvaluationItem("Pest control log", "Health", 1, 1.0, "")));
    Evaluation later = evaluation(
        2025, 80, List.of(new EvaluationItem("Pest control log", "Health", 2, 1.0, "")));

    assertThrows(IllegalArgumentException.class, () -> later.getChangedItems(earlier));
  }

  @Test
  void changedItemsIgnoresRemovedItems() {
    Evaluation earlier = evaluation(
        2023,
        70,
        List.of(
            new EvaluationItem("Pest control log", "Health", 1, 1.0, ""),
            new EvaluationItem("Windows", "Building", 3, 1.0, "")));
    Evaluation later = evaluation(
        2025, 70, List.of(new EvaluationItem("Pest control log", "Health", 1, 1.0, "")));

    assertTrue(later.getChangedItems(earlier).isEmpty());
  }

  @Test
  void notApplicableItemHasUnknownSeverityAndNanScore() {
    EvaluationItem item = new EvaluationItem("Pools", "Amenities", null, 1.0, "");

    assertFalse(item.isApplicable());
    assertEquals(Severity.UNKNOWN, item.getSeverity());
    assertTrue(Double.isNaN(item.getNormalizedScore()));
  }

  @Test
  void summaryMentionsYearAndScore() {
    Evaluation evaluation = evaluation(2025, 85, List.of());

    assertTrue(evaluation.getSummary().contains("2025"));
    assertTrue(evaluation.getSummary().contains("85"));
  }

  @Test
  void getItemRejectsBlankName() {
    Evaluation evaluation = evaluation(
        2025, 85, List.of(new EvaluationItem("Windows", "Building", 3, 1.0, "")));

    assertTrue(evaluation.getItem("  ").isEmpty());
  }

  @Test
  void getItemsInCategoryRejectsBlankCategory() {
    Evaluation evaluation = evaluation(
        2025, 85, List.of(new EvaluationItem("Windows", "Building", 3, 1.0, "")));

    assertTrue(evaluation.getItemsInCategory(null).isEmpty());
    assertTrue(evaluation.getItemsInCategory("  ").isEmpty());
  }

  @Test
  void improvementWithNullPreviousIsFalse() {
    assertFalse(evaluation(2025, 85, List.of()).isImprovementOver(null));
  }

  @Test
  void changedItemsWithNullPreviousIsEmpty() {
    assertTrue(evaluation(2025, 85, List.of()).getChangedItems(null).isEmpty());
  }

  @Test
  void changedItemsSkipsNotApplicableItems() {
    Evaluation earlier = evaluation(
        2023, 70, List.of(new EvaluationItem("Pools", "Amenities", null, 1.0, "")));
    Evaluation later = evaluation(
        2025, 80, List.of(new EvaluationItem("Pools", "Amenities", null, 1.0, "")));

    assertTrue(later.getChangedItems(earlier).isEmpty());
  }

  @Test
  void proactiveAndReactiveScoresAreExposed() {
    Evaluation evaluation = new Evaluation(
        "4153770", 2025, LocalDate.of(2025, 6, 1), 85, 80, 5, List.of());

    assertEquals(80, evaluation.getProactiveScore().intValue());
    assertEquals(5, evaluation.getReactiveScore().intValue());
  }

  @Test
  void itemExposesWeightAndDescription() {
    EvaluationItem item = new EvaluationItem(
        "Windows", "Building", 3, 1.5, "Window condition");

    assertEquals(1.5, item.getWeight());
    assertEquals("Window condition", item.getDescription());
  }

  @Test
  void itemSeverityAndNormalizedScoreTrackTheScore() {
    EvaluationItem high = new EvaluationItem("Pest control log", "Health", 0, 1.0, "");
    EvaluationItem medium = new EvaluationItem("Balcony guards", "Safety", 1, 1.0, "");
    EvaluationItem low = new EvaluationItem("Windows", "Building", 3, 1.0, "");

    assertEquals(Severity.HIGH, high.getSeverity());
    assertEquals(Severity.MEDIUM, medium.getSeverity());
    assertEquals(Severity.LOW, low.getSeverity());
    assertEquals(1.0, low.getNormalizedScore());
  }

  private static Evaluation evaluation(int year, int score, List<EvaluationItem> items) {
    return new Evaluation(
        "4153770", year, LocalDate.of(year, 6, 1), score, score, 0, items);
  }
}
