package use_case.search.normalization;

/** Removes punctuation and replaces it with spaces. */
final class PunctuationHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return value.replace("'", "")
        .replace("’", "")
        .replaceAll("[^A-Z0-9 ]", " ");
  }
}
