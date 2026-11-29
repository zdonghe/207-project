package use_case.search;

/** Thrown when building data cannot be loaded. */
public class BuildingDataAccessException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates an exception with a message. */
  public BuildingDataAccessException(String message) {
    super(message);
  }

  /** Creates an exception with a message and cause. */
  public BuildingDataAccessException(String message, Throwable cause) {
    super(message, cause);
  }
}
