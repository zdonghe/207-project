package interface_adapter.load_favourites;

import java.util.ArrayList;

import use_case.load_favourites.LoadFavouritesOutputBoundary;
import use_case.load_favourites.LoadFavouritesOutputData;

/**
 * The presenter for the Load Favourites use case.
 * Converts the interactor's output into state
 * that can be displayed by the Swing GUI.
 */
public class LoadFavouritesPresenter
        implements LoadFavouritesOutputBoundary {

    private final LoadFavouritesViewModel viewModel;

    /**
     * Constructs the Load Favourites presenter.
     *
     * @param viewModel the ViewModel to update
     */
    public LoadFavouritesPresenter(
            LoadFavouritesViewModel viewModel) {
        this.viewModel = viewModel;
    }

    /**
     * Updates the ViewModel when favourites are loaded successfully.
     *
     * @param outputData the saved building identifiers
     */
    @Override
    public void prepareSuccessView(LoadFavouritesOutputData outputData) {

        // Create a new state for the successful result.
        LoadFavouritesState state = new LoadFavouritesState();

        // Populate it with the saved building RSNs.
        state.setFavourites(outputData.getFavourites());
        state.setBuildings(outputData.getBuildings());
        state.setMessage("Favourites loaded successfully!");
        state.setSuccess(true);

        // Update the ViewModel and notify the GUI.
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }

    /**
     * Updates the ViewModel when loading favourites fails.
     *
     * @param errorMessage the reason loading failed
     */
    @Override
    public void prepareFailView(String errorMessage) {

        // Create a new state containing the error.
        LoadFavouritesState state = new LoadFavouritesState();

        state.setFavourites(new ArrayList<>());
        state.setMessage(errorMessage);
        state.setSuccess(false);

        // Update the ViewModel and notify the GUI.
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }
}
