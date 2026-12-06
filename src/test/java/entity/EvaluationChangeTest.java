package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests change records between two evaluations. */
class EvaluationChangeTest {

  @Test
  void exposesChangeDetails() {
    EvaluationChange change = new EvaluationChange(" Pest Control Log ", 1, 3);

    assertEquals("Pest Control Log", change.getItemName());
    assertEquals(1, change.getPreviousScore());
    assertEquals(3, change.getCurrentScore());
    assertEquals(2, change.getDelta());
    assertEquals("Pest Control Log: 1 -> 3", change.getDescription());
    assertTrue(change.isImprovement());
  }

  @Test
  void nullItemNameBecomesEmpty() {
    EvaluationChange change = new EvaluationChange(null, 3, 1);

    assertEquals("", change.getItemName());
  }
}
