package view;

import java.awt.Color;
import java.awt.GraphicsEnvironment;

/** Shared motion settings and colour interpolation. */
final class Motion {
  private static final String ENABLED_PROPERTY = "rentsafe.animations";

  private Motion() {
  }

  static boolean enabled() {
    return !GraphicsEnvironment.isHeadless()
        && !"false".equalsIgnoreCase(System.getProperty(ENABLED_PROPERTY));
  }

  static float easeOutCubic(float progress) {
    float clamped = Math.max(0f, Math.min(1f, progress));
    float remaining = 1f - clamped;
    return 1f - remaining * remaining * remaining;
  }

  static Color blend(Color from, Color to, float progress) {
    float clamped = Math.max(0f, Math.min(1f, progress));
    int red = Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped);
    int green = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped);
    int blue = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped);
    return new Color(red, green, blue);
  }
}
