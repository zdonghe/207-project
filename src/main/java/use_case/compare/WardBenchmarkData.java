package use_case.compare;

/** Ward average and peer-sample information for one building. */
public final class WardBenchmarkData {
  private final String ward;
  private final boolean available;
  private final Double averageCurrentScore;
  private final int peerBuildingCount;
  private final Double differenceFromAverage;
  private final String message;

  /** Creates an available or unavailable ward benchmark. */
  public WardBenchmarkData(
      String ward,
      boolean available,
      Double averageCurrentScore,
      int peerBuildingCount,
      Double differenceFromAverage,
      String message) {
    this.ward = ward == null ? "" : ward;
    this.available = available;
    this.averageCurrentScore = averageCurrentScore;
    this.peerBuildingCount = peerBuildingCount;
    this.differenceFromAverage = differenceFromAverage;
    this.message = message == null ? "" : message;
  }

  public String getWard() {
    return ward;
  }

  public boolean isAvailable() {
    return available;
  }

  public Double getAverageCurrentScore() {
    return averageCurrentScore;
  }

  public int getPeerBuildingCount() {
    return peerBuildingCount;
  }

  public Double getDifferenceFromAverage() {
    return differenceFromAverage;
  }

  public String getMessage() {
    return message;
  }
}
