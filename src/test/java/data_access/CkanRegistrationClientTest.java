package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.search.BuildingDataAccessException;

class CkanRegistrationClientTest {
  private static final URI ENDPOINT = URI.create("https://example.test/datastore_search");

  /** A response shaped like the registration dataset's datastore_search output. */
  private static final String RESPONSE = "{\"success\":true,\"result\":{"
      + "\"resource_id\":\"3ad76a8c-0518-4df2-b94e-8c747d62f8c1\","
      + "\"records\":[{\"_id\":1,\"RSN\":\"4153770\",\"YEAR_BUILT\":\"1957\","
      + "\"SITE_ADDRESS\":\"44 BALLIOL ST\",\"PROP_MANAGEMENT_COMPANY_NAME\":"
      + "\"  BALLIOL MANAGEMENT INC.  \"}],\"total\":1}}";

  private final List<URI> requests = new ArrayList<>();

  @Test
  void returnsTheTrimmedManagementCompany() {
    Optional<String> company = client(RESPONSE).findManagementCompany("4153770");

    assertEquals(Optional.of("BALLIOL MANAGEMENT INC."), company);
  }

  @Test
  void asksTheRegistrationResourceForExactlyThatBuilding() {
    client(RESPONSE).findManagementCompany(" 4153770 ");

    String request = URLDecoder.decode(requests.get(0).toString(), StandardCharsets.UTF_8);
    assertEquals(1, requests.size());
    assertTrue(request.startsWith("https://example.test/datastore_search?"));
    assertTrue(request.contains("resource_id=3ad76a8c-0518-4df2-b94e-8c747d62f8c1"));
    assertTrue(request.contains("filters={\"RSN\":\"4153770\"}"));
  }

  @Test
  void skipsRecordsWithoutACompanyAndUsesTheNextOne() {
    String json = "{\"success\":true,\"result\":{\"records\":["
        + "{\"RSN\":\"1\",\"PROP_MANAGEMENT_COMPANY_NAME\":\"\"},"
        + "{\"RSN\":\"1\",\"PROP_MANAGEMENT_COMPANY_NAME\":\"Second Co\"}]}}";

    assertEquals(Optional.of("Second Co"), client(json).findManagementCompany("1"));
  }

  @Test
  void ignoresRecordsOfOtherBuildings() {
    String json = "{\"success\":true,\"result\":{\"records\":["
        + "{\"RSN\":\"2\",\"PROP_MANAGEMENT_COMPANY_NAME\":\"Other Co\"}]}}";

    assertEquals(Optional.empty(), client(json).findManagementCompany("1"));
  }

  @Test
  void noRecordsMeansNoCompany() {
    String json = "{\"success\":true,\"result\":{\"records\":[],\"total\":0}}";

    assertEquals(Optional.empty(), client(json).findManagementCompany("999"));
  }

  @Test
  void blankIdIsNotLookedUp() {
    assertEquals(Optional.empty(), client(RESPONSE).findManagementCompany("  "));
    assertEquals(Optional.empty(), client(RESPONSE).findManagementCompany(null));
    assertTrue(requests.isEmpty());
  }

  @Test
  void failedRequestsBecomeDataAccessErrors() {
    CkanRegistrationClient offline = new CkanRegistrationClient(ENDPOINT, uri -> {
      throw new IOException("offline");
    });

    assertFails(() -> offline.findManagementCompany("1"));
  }

  @Test
  void unusableResponsesBecomeDataAccessErrors() {
    assertFails(() -> client("").findManagementCompany("1"));
    assertFails(() -> client("not json").findManagementCompany("1"));
    assertFails(() -> client("{\"success\":false}").findManagementCompany("1"));
    assertFails(() -> client("{\"success\":true}").findManagementCompany("1"));
    assertFails(() -> client("[]").findManagementCompany("1"));
  }

  @Test
  void doesNotUseTheSnapshotWhenTheServiceAnswers() {
    CkanRegistrationClient online = new CkanRegistrationClient(
        ENDPOINT,
        CkanRegistrationClient.withSnapshotFallback(uri -> RESPONSE, "/data/nope.json"));

    assertEquals(Optional.of("BALLIOL MANAGEMENT INC."), online.findManagementCompany("4153770"));
  }

  @Test
  void failsWhenTheServiceIsUnreachableAndThereIsNoSnapshot() {
    CkanRegistrationClient offline = new CkanRegistrationClient(
        ENDPOINT,
        CkanRegistrationClient.withSnapshotFallback(
            uri -> {
              throw new IOException("offline");
            },
            "/data/nope.json"));

    assertFails(() -> offline.findManagementCompany("4153770"));
  }

  @Test
  void usesTheBundledSnapshotWhenTheServiceIsOffline() {
    CkanRegistrationClient offline = new CkanRegistrationClient(
        ENDPOINT,
        CkanRegistrationClient.withSnapshotFallback(
            uri -> {
              throw new IOException("offline");
            },
            CkanRegistrationClient.SNAPSHOT_RESOURCE));

    Map<String, String> expected = Map.of(
        "4153757", "AMELIN PROPERTY MANAGEMENT",
        "4153758", "PARK PROPERTY MANAGEMENT INC.",
        "4153759", "PARK PROPERTY MANAGEMENT INC.",
        "4153762", "GREENROCK PROPERTY MANAGEMENT LIMITED",
        "4153763", "AMELIN PROPERTY MANAGEMENT",
        "4153764", "IMPERRA GENERAL MANAGMENT",
        "4153772", "GREENWIN CORP.",
        "4244920", "SHIPLAKE PROPERTIES LTD.",
        "5359223", "BRUSHSTONE PROPERTIES LTD");

    for (Map.Entry<String, String> entry : expected.entrySet()) {
      assertEquals(Optional.of(entry.getValue()),
          offline.findManagementCompany(entry.getKey()));
    }
    assertEquals(Optional.empty(), offline.findManagementCompany("4153770"));
  }

  @Test
  void malformedSnapshotBecomesDataAccessError() {
    CkanRegistrationClient offline = new CkanRegistrationClient(
        ENDPOINT,
        CkanRegistrationClient.withSnapshotFallback(
            uri -> {
              throw new IOException("offline");
            },
            "/data/malformed.json"));

    assertFails(() -> offline.findManagementCompany("4153770"));
  }

  @Test
  void malformedLiveResponseDoesNotFallBackToSnapshot() {
    CkanRegistrationClient client = new CkanRegistrationClient(
        ENDPOINT,
        CkanRegistrationClient.withSnapshotFallback(
            uri -> "not json",
            CkanRegistrationClient.SNAPSHOT_RESOURCE));

    assertFails(() -> client.findManagementCompany("4244920"));
  }

  private CkanRegistrationClient client(String body) {
    return new CkanRegistrationClient(ENDPOINT, uri -> {
      requests.add(uri);
      return body;
    });
  }

  private static void assertFails(Runnable action) {
    try {
      action.run();
    } catch (BuildingDataAccessException expected) {
      return;
    }
    throw new AssertionError("expected a BuildingDataAccessException");
  }
}
