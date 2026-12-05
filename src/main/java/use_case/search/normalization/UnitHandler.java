package use_case.search.normalization;

/** Removes unit, apartment, and suite suffixes from search text. */
final class UnitHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return value
        .replaceAll("\\b(?:UNIT|APT|APARTMENT|SUITE|STE)\\s*#?\\s*[A-Z0-9-]+", " ")
        .replaceAll("#\\s*[A-Z0-9-]+", " ");
  }
}
