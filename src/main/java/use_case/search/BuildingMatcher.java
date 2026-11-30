package use_case.search;

import entity.Building;
import java.util.Locale;

/** Matches and ranks buildings against a search query. */
public final class BuildingMatcher {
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
   * Returns the text to send to CKAN. A leading {@code Ward} is removed so a
   * ward-number query reaches the datastore.
   *
   * @param query the user query
   * @return the CKAN query text
   */
  public static String ckanQuery(String query) {
    String raw = query == null ? "" : query.trim();
    if (normalize(raw).startsWith("WARD ")) {
      String stripped = raw.replaceFirst("(?i)^ward\\s+", "").trim();
      return stripped.isBlank() ? raw : stripped;
    }
    return raw;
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
   * Normalizes text for matching by removing punctuation and collapsing spaces.
   *
   * @param value the text to normalize
   * @return the normalized text
   */
  public static String normalize(String value) {
    if (value == null) {
      return "";
    }
    String normalized = value.toUpperCase(Locale.ROOT)
        .replace("'", "")
        .replace("’", "")
        .replaceAll("[^A-Z0-9 ]", " ");
    return normalized.replaceAll("\\s+", " ").trim();
  }

  private static String normalizeWard(String normalizedQuery) {
    if (normalizedQuery.startsWith("WARD ")) {
      return normalizedQuery.substring(5).trim();
    }
    return normalizedQuery;
  }
}
