package interface_adapter.search;

/** One display-ready row in the search results table. */
public final class SearchRow {
  private final String rsn;
  private final String displayName;
  private final String address;
  private final String ward;
  private final String wardName;
  private final Integer latestScore;
  private final Integer evaluationYear;
  private final int evaluationCount;

  /** Creates a row from presenter-supplied display values. */
  public SearchRow(
      String rsn,
      String displayName,
      String address,
      String ward,
      String wardName,
      Integer latestScore,
      Integer evaluationYear,
      int evaluationCount) {
    this.rsn = rsn == null ? "" : rsn;
    this.displayName = displayName == null ? "" : displayName;
    this.address = address == null ? "" : address;
    this.ward = ward == null ? "" : ward;
    this.wardName = wardName == null ? "" : wardName;
    this.latestScore = latestScore;
    this.evaluationYear = evaluationYear;
    this.evaluationCount = evaluationCount;
  }

  public String getRsn() {
    return rsn;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getAddress() {
    return address;
  }

  public String getWard() {
    return ward;
  }

  public String getWardName() {
    return wardName;
  }

  public Integer getLatestScore() {
    return latestScore;
  }

  public Integer getEvaluationYear() {
    return evaluationYear;
  }

  public int getEvaluationCount() {
    return evaluationCount;
  }
}
