package integration;

import data_access.save_favourite.JsonFavouriteRepository;
import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesPresenter;
import interface_adapter.load_favourites.LoadFavouritesState;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import interface_adapter.save_favourite.SaveFavouriteController;
import interface_adapter.save_favourite.SaveFavouritePresenter;
import interface_adapter.save_favourite.SaveFavouriteViewModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import use_case.load_favourites.LoadFavouritesInteractor;
import use_case.save_favourite.SaveFavouriteInteractor;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the Save and Load Favourites use cases.
 * Verifies that controllers, interactors, presenters,
 * ViewModels, and JSON persistence work together.
 */
public class FavouritesIntegrationTest {

    @TempDir
    Path tempDir;

    /**
     * Tests saving a building and loading it after
     * recreating the repository.
     */
    @Test
    public void testSaveAndLoadFavourites() {

        // Create a temporary JSON file.
        Path file = tempDir.resolve("favourites.json");

        // Create the real repository.
        JsonFavouriteRepository repository =
                new JsonFavouriteRepository(file);

        // Set up the Save Favourite use case.
        SaveFavouriteViewModel saveViewModel =
                new SaveFavouriteViewModel();

        SaveFavouritePresenter savePresenter =
                new SaveFavouritePresenter(saveViewModel);

        SaveFavouriteInteractor saveInteractor =
                new SaveFavouriteInteractor(
                        repository, savePresenter);

        SaveFavouriteController saveController =
                new SaveFavouriteController(saveInteractor);

        // Simulate saving a building from the GUI.
        saveController.execute("12345");

        // Verify that saving succeeded.
        assertTrue(saveViewModel.getState().isSuccess());
        assertEquals("12345",
                saveViewModel.getState().getRsn());

        // Simulate restarting the application by
        // creating a new repository using the same file.
        JsonFavouriteRepository newRepository =
                new JsonFavouriteRepository(file);

        // Set up the Load Favourites use case.
        LoadFavouritesViewModel loadViewModel =
                new LoadFavouritesViewModel();

        LoadFavouritesPresenter loadPresenter =
                new LoadFavouritesPresenter(loadViewModel);

        LoadFavouritesInteractor loadInteractor =
                new LoadFavouritesInteractor(
                        newRepository, loadPresenter);

        LoadFavouritesController loadController =
                new LoadFavouritesController(loadInteractor);

        // Simulate opening the My Favourites section.
        loadController.execute();

        // Verify that the saved building was loaded.
        LoadFavouritesState state = loadViewModel.getState();

        assertTrue(state.isSuccess());
        assertEquals(List.of("12345"), state.getFavourites());
        assertEquals("Favourites loaded successfully!",
                state.getMessage());
    }

    /**
     * Tests loading favourites when no buildings
     * have been saved.
     */
    @Test
    public void testLoadWithoutSavedFavourites() {

        Path file = tempDir.resolve("favourites.json");

        JsonFavouriteRepository repository =
                new JsonFavouriteRepository(file);

        LoadFavouritesViewModel viewModel =
                new LoadFavouritesViewModel();

        LoadFavouritesPresenter presenter =
                new LoadFavouritesPresenter(viewModel);

        LoadFavouritesInteractor interactor =
                new LoadFavouritesInteractor(
                        repository, presenter);

        LoadFavouritesController controller =
                new LoadFavouritesController(interactor);

        // Load favourites from an empty repository.
        controller.execute();

        // Verify that loading succeeds with an empty list.
        assertTrue(viewModel.getState().isSuccess());
        assertTrue(viewModel.getState()
                .getFavourites().isEmpty());
    }
}
