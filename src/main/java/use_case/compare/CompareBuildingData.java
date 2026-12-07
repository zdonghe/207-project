package use_case.compare;

import entity.Building;
import entity.Evaluation;
import java.util.Optional;

/** Display-independent profile and benchmark information for one compared building. */
public final class CompareBuildingData {
  private final String rsn;
  private final String address;
  private final String ward;
  private final String wardName;
  private final Integer latestYear;
  private final Integer latestCurrentScore;
  private final int evaluationCount;
  private final WardBenchmarkData wardBenchmark;

  /** Creates comparison data from a building and its calculated ward benchmark. */
  public CompareBuildingData(Building building, WardBenchmarkData wardBenchmark) {
    this.rsn = building.getRsn();
    this.address = building.getAddress();
    this.ward = building.getWard();
    this.wardName = building.getWardName();
    Optional<Evaluation> latest = building.getLatestEvaluation();
    this.latestYear = latest.map(Evaluation::getYear).orElse(null);
    this.latestCurrentScore = latest.map(Evaluation::getCurrentScore).orElse(null);
    this.evaluationCount = building.getEvaluationHistory().size();
    this.wardBenchmark = wardBenchmark;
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

  public Integer getLatestYear() {
    return latestYear;
  }

  public Integer getLatestCurrentScore() {
    return latestCurrentScore;
  }

  public int getEvaluationCount() {
    return evaluationCount;
  }

  public WardBenchmarkData getWardBenchmark() {
    return wardBenchmark;
  }

  /** Returns if the building has evaluation data. */
  public boolean hasEvaluationData() {
    return evaluationCount > 0;
  }
}
