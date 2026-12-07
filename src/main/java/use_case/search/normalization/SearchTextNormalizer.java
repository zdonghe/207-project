package use_case.search.normalization;

/** Runs search text through the normalization pipeline. */
public final class SearchTextNormalizer {
  private final NormalizationHandler first;

  /** Builds the normalization pipeline. */
  public SearchTextNormalizer() {
    final NormalizationHandler trimCase = new TrimCaseHandler();
    final NormalizationHandler accents = new AccentHandler();
    final NormalizationHandler units = new UnitHandler();
    final NormalizationHandler punctuation = new PunctuationHandler();
    final NormalizationHandler streetTypes = new StreetTypeHandler();
    final NormalizationHandler directions = new DirectionHandler();
    final NormalizationHandler whitespace = new WhitespaceHandler();

    trimCase.setNext(accents);
    accents.setNext(units);
    units.setNext(punctuation);
    punctuation.setNext(streetTypes);
    streetTypes.setNext(directions);
    directions.setNext(whitespace);
    first = trimCase;
  }

  /** Normalizes text for matching. */
  public String normalize(String value) {
    return first.handle(value);
  }
}
