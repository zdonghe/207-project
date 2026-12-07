package use_case.search.normalization;

/** Removes unit, apartment, and suite suffixes from search text. */
final class UnitHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return value
        .replaceAll("\\b(?:UNIT|APT|APARTMENT|SUITE)\\.?\\s*#?\\s*[A-Z0-9-]+", " ")
        .replaceAll("\\bSTE\\.?\\s*#?\\s*[0-9][A-Z0-9-]*", " ")
        .replaceAll("#\\s*[A-Z0-9-]+", " ");
  }
}
