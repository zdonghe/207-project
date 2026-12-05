package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests display formatting and table sorting. */
class DisplayFormatTest {

  @Test
  void scoreComparatorSortsNumbersNotText() {
    List<String> scores = new ArrayList<>(List.of("100/100", "9/100", "99/100", "N/A"));

    scores.sort(DisplayFormat.scoreComparator());

    assertEquals(List.of("N/A", "9/100", "99/100", "100/100"), scores);
  }

  @Test
  void scoreHandlesMissingValue() {
    assertEquals("N/A", DisplayFormat.score(null));
    assertEquals("81/100", DisplayFormat.score(81));
  }
}
