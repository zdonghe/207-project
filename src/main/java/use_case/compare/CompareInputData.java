package use_case.compare;

/** Request data identifying the two buildings selected for comparison. */
public final class CompareInputData {
  private final String firstRsn;
  private final String secondRsn;

  /** Creates a comparison request from two building RSNs. */
  public CompareInputData(String firstRsn, String secondRsn) {
    this.firstRsn = firstRsn == null ? "" : firstRsn.trim();
    this.secondRsn = secondRsn == null ? "" : secondRsn.trim();
  }

  public String getFirstRsn() {
    return firstRsn;
  }

  public String getSecondRsn() {
    return secondRsn;
  }
}
