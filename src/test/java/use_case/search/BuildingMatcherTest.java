package use_case.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Building;
import org.junit.jupiter.api.Test;

/** Tests query normalization, matching, and ranking. */
class BuildingMatcherTest {

  @Test
  void exactRsnMatchesIgnoringCase() {
    assertTrue(BuildingMatcher.matches(building(), "4153770"));
    assertTrue(BuildingMatcher.matches(building(), " 4153770 "));
  }

  @Test
  void addressIgnoresPunctuation() {
    assertTrue(BuildingMatcher.matches(building(), "44 BALLIOL ST."));
    assertTrue(BuildingMatcher.matches(building(), "balliol st"));
  }

  @Test
  void wardNumberAcceptsWardPrefix() {
    assertTrue(BuildingMatcher.matches(building(), "12"));
    assertTrue(BuildingMatcher.matches(building(), "Ward 12"));
  }

  @Test
  void wardNameIgnoresPunctuationAndCase() {
    assertTrue(BuildingMatcher.matches(building(), "Toronto-St. Paul's"));
    assertTrue(BuildingMatcher.matches(building(), "toronto st pauls"));
  }

  @Test
  void scoresDoNotCreateMatches() {
    assertFalse(BuildingMatcher.matches(building(), "81"));
    assertFalse(BuildingMatcher.matches(building(), "2026"));
  }

  @Test
  void punctuationOnlyQueryDoesNotMatch() {
    assertFalse(BuildingMatcher.matches(building(), "!!!"));
  }

  @Test
  void nullAndBlankInputsDoNotMatch() {
    assertFalse(BuildingMatcher.matches(null, "BALLIOL"));
    assertFalse(BuildingMatcher.matches(building(), null));
    assertFalse(BuildingMatcher.matches(building(), "   "));
    assertEquals("", BuildingMatcher.normalize(null));
  }

  @Test
  void normalizedAddressVariantsMatch() {
    assertTrue(BuildingMatcher.matches(building(), "44 Balliol Street"));
    assertTrue(BuildingMatcher.matches(building(), "44 Balliol St Unit 5"));
    assertTrue(BuildingMatcher.matches(building(), "44 Balliol St Apt. 5"));
  }

  @Test
  void fullDirectionMatchesAbbreviatedAddress() {
    Building building = new Building(
        "1", "123 MAIN ST N", "12", "Toronto-St. Paul's", 1960, 10, 100, "PRIVATE",
        "", 43.7, -79.4);

    assertTrue(BuildingMatcher.matches(building, "123 Main St North"));
  }

  @Test
  void ckanQueryStripsWardPrefix() {
    assertEquals("12", BuildingMatcher.ckanQuery("Ward 12"));
    assertEquals("BALLIOL", BuildingMatcher.ckanQuery("BALLIOL"));
    assertEquals("Toronto-St. Paul's", BuildingMatcher.ckanQuery("Ward Toronto-St. Paul's"));
  }

  @Test
  void ckanQueryRemovesUnitsAndTrailingAddressTerms() {
    assertEquals("44 Balliol", BuildingMatcher.ckanQuery("44 Balliol Street"));
    assertEquals("44 Balliol", BuildingMatcher.ckanQuery("44 Balliol St."));
    assertEquals("44 Balliol", BuildingMatcher.ckanQuery("44 Balliol St Unit 5"));
    assertEquals("44 Balliol", BuildingMatcher.ckanQuery("44 Balliol St Apt. 5"));
    assertEquals("44 Balliol", BuildingMatcher.ckanQuery("44 Balliol St #5"));
    assertEquals("123 Main", BuildingMatcher.ckanQuery("123 Main St North"));
    assertEquals("123 Main", BuildingMatcher.ckanQuery("123 Main St N"));
  }

  @Test
  void ckanQueryFallsBackWhenQueryBecomesEmpty() {
    assertEquals("", BuildingMatcher.ckanQuery(null));
    assertEquals("", BuildingMatcher.ckanQuery("   "));
    assertEquals("Unit 5", BuildingMatcher.ckanQuery("Unit 5"));
  }

  @Test
  void rankPlacesExactRsnAndAddressFirst() {
    assertEquals(0, BuildingMatcher.rank(result("4153770", "44 BALLIOL ST"), "4153770"));
    assertEquals(1, BuildingMatcher.rank(result("1", "44 BALLIOL ST"), "44 BALLIOL ST."));
    assertEquals(2, BuildingMatcher.rank(result("1", "44 BALLIOL ST"), "44"));
    assertEquals(4, BuildingMatcher.rank(result("1", "44 BALLIOL ST"), "Ward 12"));
    assertEquals(5, BuildingMatcher.rank(result("1", "44 BALLIOL ST"), "!!!"));
  }

  private static Building building() {
    Building building = new Building(
        "4153770", "44 BALLIOL ST", "12", "Toronto-St. Paul's", 1957, 4, 30, "PRIVATE",
        "", 43.7, -79.4);
    return building;
  }

  private static SearchResult result(String rsn, String address) {
    return new SearchResult(
        rsn, address, address, "12", "Toronto-St. Paul's", 81, 2026, 2);
  }
}
