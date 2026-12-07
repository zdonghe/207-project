package use_case.search.normalization;

/** Collapses repeated whitespace and trims the result. */
final class WhitespaceHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return value.replaceAll("\\s+", " ").trim();
  }
}
