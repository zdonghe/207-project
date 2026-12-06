package use_case.remove_favourite;

import java.io.IOException;
import use_case.save_favourite.FavouriteRepository;

/**
 * Handles removing a building from saved favourites.
 */
public class RemoveFavouriteInteractor implements RemoveFavouriteInputBoundary {

  private final FavouriteRepository repository;
  private final RemoveFavouriteOutputBoundary outputBoundary;

  /**
   * Creates the remove favourite interactor.
   *
   * @param repository     the favourites repository
   * @param outputBoundary the output boundary
   */
  public RemoveFavouriteInteractor(
      FavouriteRepository repository,
      RemoveFavouriteOutputBoundary outputBoundary) {
    this.repository = repository;
    this.outputBoundary = outputBoundary;
  }

  @Override
  public void execute(String rsn) {
    if (rsn == null || rsn.isBlank()) {
      outputBoundary.prepareFailView("Please select a favourite to remove.");
      return;
    }

    try {
      String normalizedRsn = rsn.trim();

      if (!repository.contains(normalizedRsn)) {
        outputBoundary.prepareFailView("Building is not in favourites.");
        return;
      }

      repository.remove(normalizedRsn);
      outputBoundary.prepareSuccessView(
          new RemoveFavouriteOutputData(normalizedRsn));

    } catch (IOException exception) {
      outputBoundary.prepareFailView("Unable to remove favourite.");
    }
  }
}
