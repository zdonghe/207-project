package use_case.remove_favourite;

/**
 * Input boundary for removing a saved favourite.
 */
public interface RemoveFavouriteInputBoundary {

  /**
   * Removes a building from the favourites list.
   *
   * @param rsn the building's registration number
   */
  void execute(String rsn);
}

