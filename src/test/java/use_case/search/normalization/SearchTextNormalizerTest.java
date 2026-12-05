package use_case.search.normalization;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests the query normalization chain. */
class SearchTextNormalizerTest {
  private final SearchTextNormalizer normalizer = new SearchTextNormalizer();

  @Test
  void normalizesCaseAccentsPunctuationAndDirections() {
    assertEquals(
        "ECOLE ST PAULS NORTH",
        normalizer.normalize("  École-St. Paul's  N  "));
  }

  @Test
  void expandsStreetTypes() {
    assertEquals("123 MAIN STREET", normalizer.normalize("123 Main St."));
    assertEquals("123 MAIN STREET NORTH", normalizer.normalize("123 Main St N"));
    assertEquals("123 MAIN BOULEVARD", normalizer.normalize("123 Main Blvd"));
  }

  @Test
  void doesNotExpandSaintInPlaceNames() {
    assertEquals("ST PAULS", normalizer.normalize("St. Paul's"));
  }

  @Test
  void removesUnitSuffixes() {
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St Unit 5"));
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St #5"));
  }

  @Test
  void punctuationOnlyBecomesEmpty() {
    assertEquals("", normalizer.normalize("!!!"));
  }

  @Test
  void nullBecomesEmpty() {
    assertEquals("", normalizer.normalize(null));
  }
}
