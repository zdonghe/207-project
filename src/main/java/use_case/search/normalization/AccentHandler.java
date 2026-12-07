package use_case.search.normalization;

import java.text.Normalizer;

/** Removes combining marks from accented characters. */
final class AccentHandler extends AbstractNormalizationHandler {
  @Override
  protected String normalize(String value) {
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "");
  }
}
