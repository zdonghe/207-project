package use_case.compare;

/** Domain-oriented access to building evaluation histories for comparison. */
public interface EvaluationRepository {
  /** Finds one building by its exact RentSafeTO registration number (RSN). */
  BuildingLookupResult findByRsn(String rsn);

  /** Finds buildings whose ward number exactly matches the supplied ward. */
  BuildingLookupResult findByWard(String ward);
}
