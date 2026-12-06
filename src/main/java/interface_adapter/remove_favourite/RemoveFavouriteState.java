package interface_adapter.remove_favourite;

/**
 * Holds the current state of the Remove Favourite use case.
 */
public class RemoveFavouriteState {

  private String message = "";
  private boolean success;

  /**
   * Returns the current status message.
   *
   * @return the status message
   */
  public String getMessage() {
    return message;
  }

  /**
   * Updates the status message.
   *
   * @param message the new status message
   */
  public void setMessage(String message) {
    this.message = message;
  }

  /**
   * Returns whether the removal was successful.
   *
   * @return true if removal succeeded
   */
  public boolean isSuccess() {
    return success;
  }

  /**
   * Updates the success status.
   *
   * @param success whether the removal succeeded
   */
  public void setSuccess(boolean success) {
    this.success = success;
  }
}
