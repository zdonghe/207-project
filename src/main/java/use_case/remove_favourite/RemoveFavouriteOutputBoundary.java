package use_case.remove_favourite;

/**
 * Output boundary for the Remove Favourite use case.
 */
public interface RemoveFavouriteOutputBoundary {

  /**
   * Presents a successful removal.
   *
   * @param outputData information about the removed favourite
   */
  void prepareSuccessView(RemoveFavouriteOutputData outputData);

  /**
   * Presents a failed removal.
   *
   * @param errorMessage the reason the removal failed
   */
  void prepareFailView(String errorMessage);
}
