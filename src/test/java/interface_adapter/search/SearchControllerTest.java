package interface_adapter.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import use_case.search.SearchInputBoundary;
import use_case.search.SearchInputData;

/**
 * Tests that the controller forwards the view query to the search interactor.
 */
class SearchControllerTest {

  @Test
  void searchForwardsQueryToInteractor() {
    CapturingInputBoundary boundary = new CapturingInputBoundary();
    SearchController controller = new SearchController(boundary);

    controller.search("BALLIOL");

    assertEquals("BALLIOL", boundary.input.getQuery());
  }

  private static final class CapturingInputBoundary implements SearchInputBoundary {
    private SearchInputData input;

    @Override
    public void execute(SearchInputData inputData) {
      input = inputData;
    }
  }
}
