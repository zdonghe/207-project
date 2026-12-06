package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;
import org.junit.jupiter.api.Test;

class MotionTest {
  @Test
  void easeOutCubicStartsAtZeroAndEndsAtOne() {
    assertEquals(0f, Motion.easeOutCubic(0f));
    assertEquals(1f, Motion.easeOutCubic(1f));
  }

  @Test
  void easeOutCubicClampsOutOfRangeProgress() {
    assertEquals(0f, Motion.easeOutCubic(-1f));
    assertEquals(1f, Motion.easeOutCubic(2f));
  }

  @Test
  void blendReturnsTheStartingColorAtZero() {
    assertEquals(new Color(10, 20, 30), Motion.blend(
        new Color(10, 20, 30), new Color(100, 110, 120), 0f));
  }

  @Test
  void blendReturnsTheEndingColorAtOne() {
    assertEquals(new Color(100, 110, 120), Motion.blend(
        new Color(10, 20, 30), new Color(100, 110, 120), 1f));
  }

  @Test
  void blendInterpolatesEachChannel() {
    assertEquals(new Color(55, 65, 75), Motion.blend(
        new Color(10, 20, 30), new Color(100, 110, 120), 0.5f));
  }
}
