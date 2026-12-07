package use_case.search;

import entity.Building;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import use_case.search.normalization.SearchTextNormalizer;

/** Matches and ranks buildings against a search query. */
public final class BuildingMatcher {
  private static final SearchTextNormalizer NORMALIZER = new SearchTextNormalizer();
  private static final Set<String> STREET_TYPES = Set.of(
      "ST", "STREET", "AVE", "AVENUE", "RD", "ROAD", "BLVD", "BOULEVARD",
      "CRES", "CRESCENT", "DR", "DRIVE", "LN", "LANE", "PL", "PLACE",
      "SQ", "SQUARE", "TER", "TERRACE", "PKWY", "PARKWAY", "CT", "COURT",
      "HWY", "HIGHWAY");
  private static final Set<String> DIRECTIONS = Set.of(
      "N", "NORTH", "S", "SOUTH", "E", "EAST", "W", "WEST",
      "NE", "NORTHEAST", "NW", "NORTHWEST", "SE", "SOUTHEAST", "SW", "SOUTHWEST");

  private BuildingMatcher() {
  }

  /**
   * Returns whether a building matches a query by RSN, address, ward, or ward name.
   *
   * @param building the building to check
   * @param query the search text
   * @return true when the building matches
   */
  public static boolean matches(Building building, String query) {
    if (building == null || query == null) {
      return false;
    }
    String raw = query.trim();
    if (raw.isBlank()) {
      return false;
    }
    if (building.getRsn().equalsIgnoreCase(raw)) {
      return true;
    }
    String key = normalize(raw);
    if (key.isBlank()) {
      return false;
    }
    String wardKey = normalizeWard(key);
    String address = normalize(building.getAddress());
    String wardName = normalize(building.getWardName());
    return address.contains(key)
        || address.contains(wardKey)
        || normalize(building.getWard()).equals(wardKey)
        || wardName.contains(key)
        || wardName.contains(wardKey);
  }

  /**
   * Returns a recall-oriented text to send to CKAN. A leading {@code Ward} is
   * removed, along with unit designators and trailing street-type or direction
   * terms, so the datastore can return candidate records for local filtering.
   *
   * @param query the user query
   * @return the CKAN query text
   */
  public static String ckanQuery(String query) {
    String raw = query == null ? "" : query.trim();
    if (raw.isBlank()) {
      return raw;
    }

    String withoutWard = raw.replaceFirst("(?i)^ward\\s+", "").trim();
    String withoutUnits = withoutWard
        .replaceAll("(?i)\\b(?:UNIT|APT|APARTMENT|SUITE)\\.?\\s*#?\\s*[A-Z0-9-]+", " ")
        .replaceAll("(?i)\\bSTE\\.?\\s*#?\\s*[0-9][A-Z0-9-]*", " ")
        .replaceAll("#\\s*[A-Z0-9-]+", " ")
        .replaceAll("\\s+", " ")
        .trim();
    if (withoutUnits.isBlank()) {
      return raw;
    }

    String[] tokens = withoutUnits.split(" ");
    int end = tokens.length;
    while (end > 0 && isTrailingQueryToken(tokens[end - 1])) {
      end--;
    }
    if (end == 0 || end == tokens.length) {
      return withoutUnits;
    }
    return String.join(" ", Arrays.copyOf(tokens, end));
  }

  /**
   * Ranks a result against a query. Lower ranks are better.
   *
   * @param result the result row
   * @param query the search text
   * @return the rank
   */
  public static int rank(SearchResult result, String query) {
    String raw = query == null ? "" : query.trim();
    if (result.getRsn().equalsIgnoreCase(raw)) {
      return 0;
    }
    final String key = normalize(raw);
    if (key.isBlank()) {
      return 5;
    }
    final String wardKey = normalizeWard(key);
    final String address = normalize(result.getAddress());
    final String ward = normalize(result.getWard());
    final String wardName = normalize(result.getWardName());
    if (address.equals(key)) {
      return 1;
    }
    if (address.startsWith(key)) {
      return 2;
    }
    if (address.contains(key)) {
      return 3;
    }
    if (ward.equals(wardKey)) {
      return 4;
    }
    if (wardName.contains(key) || wardName.contains(wardKey)) {
      return 5;
    }
    return 6;
  }

  /**
   * Normalizes text for matching through the normalization pipeline.
   *
   * @param value the text to normalize
   * @return the normalized text
   */
  public static String normalize(String value) {
    return NORMALIZER.normalize(value);
  }

  private static String normalizeWard(String normalizedQuery) {
    if (normalizedQuery.startsWith("WARD ")) {
      return normalizedQuery.substring(5).trim();
    }
    return normalizedQuery;
  }

  private static boolean isTrailingQueryToken(String token) {
    String key = token.replaceAll("[.,]+$", "").toUpperCase(Locale.ROOT);
    return STREET_TYPES.contains(key) || DIRECTIONS.contains(key);
  }
}
