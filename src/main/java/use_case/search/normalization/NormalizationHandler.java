package use_case.search.normalization;

/** One filter in the query normalization pipeline. */
interface NormalizationHandler {
  /** Sets the next filter in the pipeline. */
  void setNext(NormalizationHandler next);

  /** Processes the value and forwards it to the next filter. */
  String handle(String value);
}
