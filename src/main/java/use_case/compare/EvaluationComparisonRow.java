package use_case.compare;

/** One pair of evaluations aligned for the comparison table and chart. */
public final class EvaluationComparisonRow {
  private final Integer firstYear;
  private final Integer secondYear;
  private final Integer firstCurrentScore;
  private final Integer secondCurrentScore;
  private final Integer firstProactiveScore;
  private final Integer secondProactiveScore;
  private final Integer firstReactiveScore;
  private final Integer secondReactiveScore;
  private final Integer currentScoreDifference;
  private final Integer proactiveScoreDifference;
  private final Integer reactiveScoreDifference;
  private final boolean yearMismatch;

  /** Creates an aligned row. Differences are null when either score is unavailable. */
  public EvaluationComparisonRow(
      Integer firstYear,
      Integer secondYear,
      Integer firstCurrentScore,
      Integer secondCurrentScore,
      Integer firstProactiveScore,
      Integer secondProactiveScore,
      Integer firstReactiveScore,
      Integer secondReactiveScore,
      boolean yearMismatch) {
    this.firstYear = firstYear;
    this.secondYear = secondYear;
    this.firstCurrentScore = firstCurrentScore;
    this.secondCurrentScore = secondCurrentScore;
    this.firstProactiveScore = firstProactiveScore;
    this.secondProactiveScore = secondProactiveScore;
    this.firstReactiveScore = firstReactiveScore;
    this.secondReactiveScore = secondReactiveScore;
    this.currentScoreDifference = difference(firstCurrentScore, secondCurrentScore);
    this.proactiveScoreDifference = difference(firstProactiveScore, secondProactiveScore);
    this.reactiveScoreDifference = difference(firstReactiveScore, secondReactiveScore);
    this.yearMismatch = yearMismatch;
  }

  private static Integer difference(Integer first, Integer second) {
    return first == null || second == null ? null : first - second;
  }

  public Integer getFirstYear() {
    return firstYear;
  }

  public Integer getSecondYear() {
    return secondYear;
  }

  public Integer getFirstCurrentScore() {
    return firstCurrentScore;
  }

  public Integer getSecondCurrentScore() {
    return secondCurrentScore;
  }

  public Integer getFirstProactiveScore() {
    return firstProactiveScore;
  }

  public Integer getSecondProactiveScore() {
    return secondProactiveScore;
  }

  public Integer getFirstReactiveScore() {
    return firstReactiveScore;
  }

  public Integer getSecondReactiveScore() {
    return secondReactiveScore;
  }

  public Integer getCurrentScoreDifference() {
    return currentScoreDifference;
  }

  public Integer getProactiveScoreDifference() {
    return proactiveScoreDifference;
  }

  public Integer getReactiveScoreDifference() {
    return reactiveScoreDifference;
  }

  public boolean isYearMismatch() {
    return yearMismatch;
  }
}
