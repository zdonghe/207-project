package use_case.compare;

/** Thrown when comparison building data cannot be retrieved from live or cached sources. */
public final class EvaluationDataAccessException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Creates an exception with a message and the underlying retrieval failure. */
  public EvaluationDataAccessException(String message, Throwable cause) {
    super(message, cause);
  }
}
