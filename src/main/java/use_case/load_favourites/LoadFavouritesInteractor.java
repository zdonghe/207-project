package use_case.load_favourites;

import java.io.IOException;
import java.util.List;
import entity.Building;
import java.util.ArrayList;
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
    private FavouriteBuildingLookup buildingLookup;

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

    /** Creates an interactor that also retrieves building details. */
    public LoadFavouritesInteractor(
            FavouriteRepository repository,
            LoadFavouritesOutputBoundary outputBoundary,
            FavouriteBuildingLookup buildingLookup) {

        this(repository, outputBoundary);
        this.buildingLookup = buildingLookup;
    }

    /** Creates output data with saved IDs and available building details. */
    private LoadFavouritesOutputData createOutputData(
            List<String> favourites) {

        List<Building> buildings = new ArrayList<>();

        if (buildingLookup != null) {
            for (String rsn : favourites) {
                buildingLookup.findByRsn(rsn).ifPresent(buildings::add);
            }
        }

        return new LoadFavouritesOutputData(favourites, buildings);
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
                        createOutputData(favourites);

            // Notify the presenter that loading succeeded.
            outputBoundary.prepareSuccessView(outputData);

        } catch (IOException exception) {

            // Notify the presenter if the favourites cannot be loaded.
            outputBoundary.prepareFailView(
                    "Unable to load favourites.");
        }
    }
}
