package use_case.search.normalization;

import java.util.Map;
import java.util.Set;

/** Expands common street-type abbreviations. */
final class StreetTypeHandler extends AbstractNormalizationHandler {
  private static final Map<String, String> STREET_TYPES = Map.ofEntries(
      Map.entry("ST", "STREET"),
      Map.entry("AVE", "AVENUE"),
      Map.entry("RD", "ROAD"),
      Map.entry("BLVD", "BOULEVARD"),
      Map.entry("CRES", "CRESCENT"),
      Map.entry("DR", "DRIVE"),
      Map.entry("LN", "LANE"),
      Map.entry("PL", "PLACE"),
      Map.entry("SQ", "SQUARE"),
      Map.entry("TER", "TERRACE"),
      Map.entry("PKWY", "PARKWAY"),
      Map.entry("CT", "COURT"),
      Map.entry("HWY", "HIGHWAY"));
  private static final Set<String> DIRECTIONS = Set.of(
      "N", "S", "E", "W", "NE", "NW", "SE", "SW",
      "NORTH", "SOUTH", "EAST", "WEST",
      "NORTHEAST", "NORTHWEST", "SOUTHEAST", "SOUTHWEST");

  @Override
  protected String normalize(String value) {
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return "";
    }
    String[] tokens = trimmed.split("\\s+");
    StringBuilder result = new StringBuilder(value.length());
    for (int index = 0; index < tokens.length; index++) {
      if (index > 0) {
        result.append(' ');
      }
      String token = tokens[index];
      String replacement = STREET_TYPES.getOrDefault(token, token);
      if (!STREET_TYPES.containsKey(token) || !shouldExpand(tokens, index)) {
        replacement = token;
      }
      result.append(replacement);
    }
    return result.toString();
  }

  private static boolean shouldExpand(String[] tokens, int index) {
    return index == tokens.length - 1
        || DIRECTIONS.contains(tokens[index + 1]);
  }
}
