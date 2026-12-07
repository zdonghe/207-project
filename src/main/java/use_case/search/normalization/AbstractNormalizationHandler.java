package use_case.search.normalization;

/** Base filter that forwards normalized text to the next filter. */
abstract class AbstractNormalizationHandler implements NormalizationHandler {
  private NormalizationHandler next;

  @Override
  public void setNext(NormalizationHandler next) {
    this.next = next;
  }

  @Override
  public final String handle(String value) {
    String normalized = normalize(value == null ? "" : value);
    return next == null ? normalized : next.handle(normalized);
  }

  protected abstract String normalize(String value);
}
