package use_case.compare;

import java.util.List;

/** Complete comparison result prepared for the presenter. */
public final class CompareOutputData {
  private final CompareBuildingData firstBuilding;
  private final CompareBuildingData secondBuilding;
  private final List<EvaluationComparisonRow> evaluationRows;
  private final boolean fromCache;
  private final boolean truncated;
  private final boolean yearMismatch;
  private final String summary;
  private final String message;

  /** Creates comparison output. */
  public CompareOutputData(
      CompareBuildingData firstBuilding,
      CompareBuildingData secondBuilding,
      List<EvaluationComparisonRow> evaluationRows,
      boolean fromCache,
      boolean truncated,
      boolean yearMismatch,
      String summary,
      String message) {
    this.firstBuilding = firstBuilding;
    this.secondBuilding = secondBuilding;
    this.evaluationRows = evaluationRows == null ? List.of() : List.copyOf(evaluationRows);
    this.fromCache = fromCache;
    this.truncated = truncated;
    this.yearMismatch = yearMismatch;
    this.summary = summary == null ? "" : summary;
    this.message = message == null ? "" : message;
  }

  public CompareBuildingData getFirstBuilding() {
    return firstBuilding;
  }

  public CompareBuildingData getSecondBuilding() {
    return secondBuilding;
  }

  public List<EvaluationComparisonRow> getEvaluationRows() {
    return evaluationRows;
  }

  public boolean isFromCache() {
    return fromCache;
  }

  public boolean isTruncated() {
    return truncated;
  }

  public boolean isYearMismatch() {
    return yearMismatch;
  }

  public String getSummary() {
    return summary;
  }

  public String getMessage() {
    return message;
  }
}
