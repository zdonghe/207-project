package data_access;

import java.io.IOException;
import java.net.URI;

/** Fetches a text response for an HTTP request. */
@FunctionalInterface
interface HttpTextFetcher {
  /**
   * Returns the response body for a URI.
   *
   * @param uri the request URI
   * @return the response body
   * @throws IOException if the request fails or returns a non-success status
   * @throws InterruptedException if the request is interrupted
   */
  String get(URI uri) throws IOException, InterruptedException;
}
