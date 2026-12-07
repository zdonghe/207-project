package data_access;

/** Indicates that a CKAN response or cached dataset could not be parsed. */
final class CkanDataException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  CkanDataException(String message) {
    super(message);
  }

  CkanDataException(String message, Throwable cause) {
    super(message, cause);
  }
}
