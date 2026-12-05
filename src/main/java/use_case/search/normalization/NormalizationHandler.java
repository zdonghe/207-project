package use_case.search.normalization;

/** One step in the query normalization chain. */
interface NormalizationHandler {
  /** Sets the next handler in the chain. */
  void setNext(NormalizationHandler next);

  /** Handles the value and forwards it to the next handler. */
  String handle(String value);
}
