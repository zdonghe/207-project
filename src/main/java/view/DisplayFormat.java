package view;

import java.util.Comparator;

/** Small formatting helpers shared by the Swing views. */
final class DisplayFormat {
  private DisplayFormat() {
  }

  static String text(Object value) {
    if (value == null) {
      return "N/A";
    }
    String text = value.toString();
    return text.isBlank() ? "N/A" : text;
  }

  static String score(Integer value) {
    return value == null ? "N/A" : value + "/100";
  }

  static Comparator<Object> scoreComparator() {
    return Comparator.comparingInt(DisplayFormat::scoreValue);
  }

  private static int scoreValue(Object value) {
    String text = value == null ? "" : value.toString();
    int slash = text.indexOf('/');
    if (slash <= 0) {
      return Integer.MIN_VALUE;
    }
    try {
      return Integer.parseInt(text.substring(0, slash));
    } catch (NumberFormatException ex) {
      return Integer.MIN_VALUE;
    }
  }
}
