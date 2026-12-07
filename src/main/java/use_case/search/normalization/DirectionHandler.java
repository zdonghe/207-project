package use_case.search.normalization;

import java.util.Map;

/** Expands common compass-direction abbreviations. */
final class DirectionHandler extends AbstractNormalizationHandler {
  private static final Map<String, String> DIRECTIONS = Map.ofEntries(
      Map.entry("N", "NORTH"),
      Map.entry("S", "SOUTH"),
      Map.entry("E", "EAST"),
      Map.entry("W", "WEST"),
      Map.entry("NE", "NORTHEAST"),
      Map.entry("NW", "NORTHWEST"),
      Map.entry("SE", "SOUTHEAST"),
      Map.entry("SW", "SOUTHWEST"));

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
      result.append(DIRECTIONS.getOrDefault(tokens[index], tokens[index]));
    }
    return result.toString();
  }
}
