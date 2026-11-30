package use_case.load_favourites;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.save_favourite.FavouriteRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Load Favourites interactor.
 * Uses fake dependencies to test loading independently
 * of JSON storage and the Swing GUI.
 */
public class LoadFavouritesInteractorTest {

    private FakeFavouriteRepository repository;
    private FakeOutputBoundary presenter;
    private LoadFavouritesInteractor interactor;

    /**
     * Creates fresh fake dependencies before each test.
     */
    @BeforeEach
    public void setUp() {
        repository = new FakeFavouriteRepository();
        presenter = new FakeOutputBoundary();

        interactor = new LoadFavouritesInteractor(
                repository, presenter);
    }

    /**
     * Tests successfully loading saved favourites.
     */
    @Test
    public void testLoadSuccess() {

        // Add two buildings to the fake repository.
        repository.favourites.add("12345");
        repository.favourites.add("67890");

        // Execute the Load Favourites use case.
        interactor.execute();

        // Verify that both buildings were loaded.
        assertNotNull(presenter.successData);
        assertEquals(
                List.of("12345", "67890"),
                presenter.successData.getFavourites());

        assertNull(presenter.failureMessage);
    }

    /**
     * Tests loading when no favourites have been saved.
     */
    @Test
    public void testLoadEmptyFavourites() {

        // Execute without saving any buildings.
        interactor.execute();

        // An empty list is a successful result.
        assertNotNull(presenter.successData);
        assertTrue(
                presenter.successData.getFavourites().isEmpty());

        assertNull(presenter.failureMessage);
    }

    /**
     * Tests handling an IOException while loading.
     */
    @Test
    public void testLoadFailure() {

        // Simulate a file-reading error.
        repository.failOnLoad = true;

        interactor.execute();

        // Verify that the error is reported.
        assertEquals(
                "Unable to load favourites.",
                presenter.failureMessage);

        assertNull(presenter.successData);
    }

    /**
     * Fake repository that stores favourites in memory.
     * Avoids accessing an actual JSON file.
     */
    private static class FakeFavouriteRepository
            implements FavouriteRepository {

        private final List<String> favourites = new ArrayList<>();
        private boolean failOnLoad;

        @Override
        public boolean contains(String rsn) {
            return favourites.contains(rsn);
        }

        @Override
        public void save(String rsn) {
            if (!favourites.contains(rsn)) {
                favourites.add(rsn);
            }
        }

        @Override
        public List<String> getAll() throws IOException {

            if (failOnLoad) {
                throw new IOException("Simulated reading error");
            }

            return new ArrayList<>(favourites);
        }

        @Override
        public void remove(String rsn) {
            favourites.remove(rsn);
        }
    }

    /**
     * Fake output boundary that records success or failure
     * without requiring a real presenter or ViewModel.
     */
    private static class FakeOutputBoundary
            implements LoadFavouritesOutputBoundary {

        private LoadFavouritesOutputData successData;
        private String failureMessage;

        @Override
        public void prepareSuccessView(
                LoadFavouritesOutputData outputData) {

            successData = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {

            failureMessage = errorMessage;
        }
    }
}
