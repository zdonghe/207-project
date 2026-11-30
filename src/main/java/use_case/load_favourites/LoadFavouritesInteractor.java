package use_case.load_favourites;

import java.io.IOException;
import java.util.List;

import use_case.save_favourite.FavouriteRepository;

/**
 * The interactor for the Load Favourites use case.
 * Retrieves previously saved favourite buildings
 * and passes the results to the output boundary.
 */
public class LoadFavouritesInteractor
        implements LoadFavouritesInputBoundary {

    private final FavouriteRepository favouriteRepository;
    private final LoadFavouritesOutputBoundary outputBoundary;

    /**
     * Constructs the Load Favourites interactor.
     *
     * @param favouriteRepository the repository storing favourites
     * @param outputBoundary the output boundary for presenting results
     */
    public LoadFavouritesInteractor(
            FavouriteRepository favouriteRepository,
            LoadFavouritesOutputBoundary outputBoundary) {

        this.favouriteRepository = favouriteRepository;
        this.outputBoundary = outputBoundary;
    }

    /**
     * Executes the Load Favourites use case.
     * Retrieves all saved building RSNs.
     */
    @Override
    public void execute() {
        try {
            // Retrieve all saved building identifiers.
            List<String> favourites = favouriteRepository.getAll();

            // Create the output data containing the favourites.
            LoadFavouritesOutputData outputData =
                    new LoadFavouritesOutputData(favourites);

            // Notify the presenter that loading succeeded.
            outputBoundary.prepareSuccessView(outputData);

        } catch (IOException exception) {

            // Notify the presenter if the favourites cannot be loaded.
            outputBoundary.prepareFailView(
                    "Unable to load favourites.");
        }
    }
}
