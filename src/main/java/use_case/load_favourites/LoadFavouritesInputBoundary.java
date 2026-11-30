package use_case.load_favourites;

/**
 * The input boundary for the Load Favourites use case.
 * Defines the operation for retrieving all saved
 * favourite buildings.
 */
public interface LoadFavouritesInputBoundary {

    /**
     * Executes the Load Favourites use case.
     * Retrieves all saved favourite buildings.
     */
    void execute();
}
