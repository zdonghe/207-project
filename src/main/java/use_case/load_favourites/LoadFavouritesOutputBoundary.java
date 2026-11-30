package use_case.load_favourites;

/**
 * The output boundary for the Load Favourites use case.
 * Defines how the interactor communicates the result
 * of loading saved buildings to the presenter.
 */
public interface LoadFavouritesOutputBoundary {

    /**
     * Prepares the view when favourites are successfully loaded.
     *
     * @param outputData the data containing saved building RSNs
     */
    void prepareSuccessView(LoadFavouritesOutputData outputData);

    /**
     * Prepares the view when loading favourites fails.
     *
     * @param errorMessage a description of why loading failed
     */
    void prepareFailView(String errorMessage);
}
