package interface_adapter.remove_favourite;

import use_case.remove_favourite.RemoveFavouriteInputBoundary;

/**
 * Controller for removing a building from favourites.
 */
public class RemoveFavouriteController {

  private final RemoveFavouriteInputBoundary interactor;

  /**
   * Creates the remove favourite controller.
   *
   * @param interactor the remove favourite input boundary
   */
  public RemoveFavouriteController(RemoveFavouriteInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Requests removal of a saved building.
   *
   * @param rsn the building's registration number
   */
  public void execute(String rsn) {
    interactor.execute(rsn);
  }
}

