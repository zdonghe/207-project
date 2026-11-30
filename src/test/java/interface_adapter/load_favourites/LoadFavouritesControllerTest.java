package interface_adapter.load_favourites;

import org.junit.jupiter.api.Test;

import use_case.load_favourites.LoadFavouritesInputBoundary;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the Load Favourites controller.
 * Verifies that the controller correctly delegates
 * requests to the input boundary.
 */
public class LoadFavouritesControllerTest {

    /**
     * Tests that executing the controller
     * calls the Load Favourites use case once.
     */
    @Test
    public void testExecute() {

        // Create a fake input boundary to track calls.
        FakeLoadFavouritesInputBoundary fakeInputBoundary =
                new FakeLoadFavouritesInputBoundary();

        // Create the controller using the fake dependency.
        LoadFavouritesController controller =
                new LoadFavouritesController(fakeInputBoundary);

        // Simulate a user requesting their saved favourites.
        controller.execute();

        // Verify that the controller called the use case.
        assertEquals(1, fakeInputBoundary.getExecutionCount());
    }

    /**
     * Fake input boundary that counts how many times
     * the Load Favourites use case is executed.
     */
    private static class FakeLoadFavouritesInputBoundary
            implements LoadFavouritesInputBoundary {

        private int executionCount;

        /**
         * Records a call to the Load Favourites use case.
         */
        @Override
        public void execute() {
            executionCount++;
        }

        /**
         * Returns the number of execution requests.
         *
         * @return the execution count
         */
        public int getExecutionCount() {
            return executionCount;
        }
    }
}
