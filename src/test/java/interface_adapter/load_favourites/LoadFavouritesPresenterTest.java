package interface_adapter.load_favourites;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.load_favourites.LoadFavouritesOutputData;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Load Favourites presenter.
 * Verifies that the presenter updates the ViewModel
 * correctly after successful or failed loading.
 */
public class LoadFavouritesPresenterTest {

    private LoadFavouritesViewModel viewModel;
    private LoadFavouritesPresenter presenter;

    /**
     * Creates a new ViewModel and presenter before each test.
     */
    @BeforeEach
    public void setUp() {
        viewModel = new LoadFavouritesViewModel();
        presenter = new LoadFavouritesPresenter(viewModel);
    }

    /**
     * Tests that successfully loaded favourites
     * are stored in the ViewModel.
     */
    @Test
    public void testPrepareSuccessView() {

        // Create output data containing two saved buildings.
        List<String> favourites = List.of("12345", "67890");

        LoadFavouritesOutputData outputData =
                new LoadFavouritesOutputData(favourites);

        // Present the successful result.
        presenter.prepareSuccessView(outputData);

        // Retrieve the updated state.
        LoadFavouritesState state = viewModel.getState();

        // Verify that the ViewModel contains the correct data.
        assertTrue(state.isSuccess());
        assertEquals(favourites, state.getFavourites());
        assertEquals(
                "Favourites loaded successfully!",
                state.getMessage());
    }

    /**
     * Tests that the presenter handles
     * an empty favourites list successfully.
     */
    @Test
    public void testPrepareEmptyFavourites() {

        LoadFavouritesOutputData outputData =
                new LoadFavouritesOutputData(List.of());

        presenter.prepareSuccessView(outputData);

        LoadFavouritesState state = viewModel.getState();

        // Loading an empty list is still successful.
        assertTrue(state.isSuccess());
        assertTrue(state.getFavourites().isEmpty());
    }

    /**
     * Tests that the presenter correctly
     * handles a failure to load favourites.
     */
    @Test
    public void testPrepareFailView() {

        // Simulate a loading error.
        presenter.prepareFailView("Unable to load favourites.");

        LoadFavouritesState state = viewModel.getState();

        // Verify that the failure is represented correctly.
        assertFalse(state.isSuccess());
        assertTrue(state.getFavourites().isEmpty());
        assertEquals(
                "Unable to load favourites.",
                state.getMessage());
    }

    /**
     * Tests that the ViewModel notifies listeners
     * when the presenter updates its state.
     */
    @Test
    public void testPropertyChangeNotification() {

        // Track how many state-change notifications occur.
        AtomicInteger notificationCount = new AtomicInteger();

        // Register a listener with the ViewModel.
        viewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                notificationCount.incrementAndGet();
            }
        });

        // Present a successful loading result.
        LoadFavouritesOutputData outputData =
                new LoadFavouritesOutputData(List.of("12345"));

        presenter.prepareSuccessView(outputData);

        // Verify that the listener was notified.
        assertEquals(1, notificationCount.get());
    }
}
