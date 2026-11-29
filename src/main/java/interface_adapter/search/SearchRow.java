package interface_adapter.search;

/** One display-ready row in the search results table. */
public final class SearchRow {
  private final String rsn;
  private final String address;
  private final String ward;
  private final String wardName;
  private final Integer latestScore;
  private final Integer evaluationYear;

  /** Creates a row from presenter-supplied display values. */
  public SearchRow(
      String rsn,
      String address,
      String ward,
      String wardName,
      Integer latestScore,
      Integer evaluationYear) {
    this.rsn = rsn == null ? "" : rsn;
    this.address = address == null ? "" : address;
    this.ward = ward == null ? "" : ward;
    this.wardName = wardName == null ? "" : wardName;
    this.latestScore = latestScore;
    this.evaluationYear = evaluationYear;
  }

  public String getRsn() {
    return rsn;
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
}
