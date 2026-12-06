package use_case.remove_favourite;

/**
 * Output data for a successfully removed favourite.
 */
public class RemoveFavouriteOutputData {

  private final String rsn;

  /**
   * Creates the output data.
   *
   * @param rsn the registration number of the removed building
   */
  public RemoveFavouriteOutputData(String rsn) {
    this.rsn = rsn;
  }

  /**
   * Returns the removed building's registration number.
   *
   * @return the building RSN
   */
  public String getRsn() {
    return rsn;
  }
}
