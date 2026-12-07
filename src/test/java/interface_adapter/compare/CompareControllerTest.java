package interface_adapter.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import use_case.compare.CompareInputBoundary;
import use_case.compare.CompareInputData;

/** Tests that the controller forwards the two selected building identifiers. */
class CompareControllerTest {

  @Test
  void compareForwardsBothRsnsToInputBoundary() {
    CapturingBoundary boundary = new CapturingBoundary();
    CompareController controller = new CompareController(boundary);

    controller.compare("4153770", "4244920");

    assertEquals("4153770", boundary.input.getFirstRsn());
    assertEquals("4244920", boundary.input.getSecondRsn());
  }

  private static final class CapturingBoundary implements CompareInputBoundary {
    private CompareInputData input;

    @Override
    public void execute(CompareInputData inputData) {
      input = inputData;
    }
  }
}
