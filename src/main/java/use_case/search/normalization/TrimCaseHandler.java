package use_case.search.normalization;

import java.util.Locale;

/** Trims and uppercases search text. */
final class TrimCaseHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return value.trim().toUpperCase(Locale.ROOT);
  }
}
