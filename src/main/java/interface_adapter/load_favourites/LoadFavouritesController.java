package interface_adapter.load_favourites;

import use_case.load_favourites.LoadFavouritesInputBoundary;

/**
 * The controller for the Load Favourites use case.
 * Allows the view to request all previously saved
 * favourite buildings.
 */
public class LoadFavouritesController {

    private final LoadFavouritesInputBoundary loadFavouritesUseCase;

    /**
     * Constructs the controller for loading favourites.
     *
     * @param loadFavouritesUseCase the input boundary
     *                              for the Load Favourites use case
     */
    public LoadFavouritesController(
            LoadFavouritesInputBoundary loadFavouritesUseCase) {
        this.loadFavouritesUseCase = loadFavouritesUseCase;
    }

    /**
     * Executes the Load Favourites use case.
     */
    public void execute() {

        // Delegate loading to the interactor through its input boundary.
        loadFavouritesUseCase.execute();
    }
}
