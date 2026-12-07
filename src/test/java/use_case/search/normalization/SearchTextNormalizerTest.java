package use_case.search.normalization;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests the query normalization pipeline. */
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
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St Unit. 5"));
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St Apt. 5"));
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St Ste. 5"));
    assertEquals("44 BALLIOL STREET", normalizer.normalize("44 Balliol St #5"));
  }

  @Test
  void doesNotTreatSainteAsSuite() {
    assertEquals("STE CATHERINE STREET", normalizer.normalize("Ste-Catherine St"));
    assertEquals("STE ANNES STREET", normalizer.normalize("Ste. Anne's St"));
  }

  @Test
  void expandsFullDirectionWordsAfterStreetTypes() {
    assertEquals("123 MAIN STREET NORTH", normalizer.normalize("123 Main St North"));
    assertEquals("123 MAIN STREET SOUTH", normalizer.normalize("123 Main St South"));
    assertEquals("123 MAIN STREET EAST", normalizer.normalize("123 Main St East"));
    assertEquals("123 MAIN STREET WEST", normalizer.normalize("123 Main St West"));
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
