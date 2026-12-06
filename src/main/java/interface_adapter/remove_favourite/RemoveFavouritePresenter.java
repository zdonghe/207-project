package interface_adapter.remove_favourite;

import use_case.remove_favourite.RemoveFavouriteOutputBoundary;
import use_case.remove_favourite.RemoveFavouriteOutputData;

/**
 * Presents the result of removing a favourite.
 */
public class RemoveFavouritePresenter implements RemoveFavouriteOutputBoundary {

  private final RemoveFavouriteViewModel viewModel;

  /**
   * Creates the remove favourite presenter.
   *
   * @param viewModel the remove favourite view model
   */
  public RemoveFavouritePresenter(RemoveFavouriteViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(RemoveFavouriteOutputData outputData) {
    RemoveFavouriteState state = new RemoveFavouriteState();
    state.setSuccess(true);
    state.setMessage("Building " + outputData.getRsn() + " removed from favourites.");

    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    RemoveFavouriteState state = new RemoveFavouriteState();
    state.setSuccess(false);
    state.setMessage(errorMessage);

    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }
}

