package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingSearchResult;

/** Tests live CKAN request building and response mapping. */
class CkanApiClientTest {
  private static final String RESPONSE = "{\"success\":true,\"result\":{\"records\":[{"
      + "\"RSN\":\"4153770\","
      + "\"SITE ADDRESS\":\"44 BALLIOL ST\","
      + "\"WARD\":\"12\","
      + "\"WARDNAME\":\"Toronto-St. Paul's\","
      + "\"YEAR BUILT\":\"1957\","
      + "\"CONFIRMED STOREYS\":\"4\","
      + "\"CONFIRMED UNITS\":\"30\","
      + "\"YEAR EVALUATED\":\"2026\","
      + "\"CURRENT BUILDING EVAL SCORE\":\"81\","
      + "\"WINDOWS\":\"3\""
      + "}]}}";

  @Test
  void searchBuildsRequestAndMapsLiveResults() {
    AtomicReference<URI> requested = new AtomicReference<>();
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"),
        uri -> {
          requested.set(uri);
          return RESPONSE;
        });

    BuildingSearchResult result = client.search("BALLIOL");

    assertFalse(result.isFromCache());
    assertEquals(1, result.getBuildings().size());
    assertEquals("4153770", result.getBuildings().get(0).getRsn());
    assertEquals(81, result.getBuildings().get(0).getLatestEvaluation()
        .orElseThrow().getCurrentScore().intValue());
    String rawQuery = requested.get().getRawQuery();
    assertTrue(rawQuery.contains("resource_id=244f7a02-da5c-425b-b55f-fbdd133dd732"));
    assertTrue(rawQuery.contains("q=BALLIOL"));
    assertTrue(rawQuery.contains("limit=1000"));
  }

  @Test
  void searchEncodesSpecialCharacters() {
    AtomicReference<URI> requested = new AtomicReference<>();
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"),
        uri -> {
          requested.set(uri);
          return "[]";
        });

    client.search("Toronto-St. Paul's");

    assertTrue(requested.get().getRawQuery().contains("q=Toronto-St.+Paul%27s"));
  }

  @Test
  void searchAppendsToExistingQuery() {
    AtomicReference<URI> requested = new AtomicReference<>();
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search?format=json"),
        uri -> {
          requested.set(uri);
          return "[]";
        });

    client.search("BALLIOL");

    assertTrue(requested.get().getRawQuery().startsWith("format=json&resource_id="));
  }

  @Test
  void blankQueryDoesNotCallApi() {
    AtomicInteger calls = new AtomicInteger();
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"),
        uri -> {
          calls.incrementAndGet();
          return RESPONSE;
        });

    BuildingSearchResult result = client.search("  ");

    assertTrue(result.getBuildings().isEmpty());
    assertFalse(result.isFromCache());
    assertEquals(0, calls.get());
  }

  @Test
  void emptySearchResultIsNotCached() {
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"), uri -> "{\"result\":{\"records\":[]}}");

    BuildingSearchResult result = client.search("MARS");

    assertTrue(result.getBuildings().isEmpty());
    assertFalse(result.isFromCache());
  }

  @Test
  void ioFailureThrowsDataAccessException() {
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"),
        uri -> {
          throw new IOException("offline");
        });

    assertThrows(BuildingDataAccessException.class, () -> client.search("BALLIOL"));
  }

  @Test
  void interruptedRequestRestoresInterruptFlag() {
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"),
        uri -> {
          throw new InterruptedException("cancelled");
        });
    try {
      assertThrows(BuildingDataAccessException.class, () -> client.search("BALLIOL"));
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  @Test
  void malformedResponseThrowsDataAccessException() {
    CkanApiClient client = new CkanApiClient(
        URI.create("https://example.test/search"), uri -> "not json");

    assertThrows(BuildingDataAccessException.class, () -> client.search("BALLIOL"));
  }
}
