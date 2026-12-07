package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import use_case.compare.EvaluationDataAccessException;

/** Tests exact RSN and ward lookups without making network requests. */
class BuildingEvaluationRepositoryTest {

  private static final String RESPONSE = "{\"success\":true,\"result\":{"
      + "\"total\":2,\"records\":["
      + "{\"RSN\":\"123\",\"SITE ADDRESS\":\"1 TEST ST\","
      + "\"WARD\":\"2\",\"YEAR EVALUATED\":\"2024\","
      + "\"CURRENT BUILDING EVAL SCORE\":\"80\"},"
      + "{\"RSN\":\"1234\",\"SITE ADDRESS\":\"2 TEST ST\","
      + "\"WARD\":\"12\",\"YEAR EVALUATED\":\"2024\","
      + "\"CURRENT BUILDING EVAL SCORE\":\"70\"}]}}";

  @Test
  void findByRsnFiltersToExactRegistrationNumber() {
    BuildingEvaluationRepository repository = repository(uri -> RESPONSE);

    var result = repository.findByRsn("123");

    assertEquals(1, result.getBuildings().size());
    assertEquals("123", result.getBuildings().get(0).getRsn());
    assertFalse(result.isFromCache());
    assertFalse(result.isTruncated());
  }

  @Test
  void findByWardUsesExactWardNumberRatherThanPrefix() {
    BuildingEvaluationRepository repository = repository(uri -> RESPONSE);

    var result = repository.findByWard("2");

    assertEquals(1, result.getBuildings().size());
    assertEquals("2", result.getBuildings().get(0).getWard());
  }

  @Test
  void blankLookupsDoNotCallSource() {
    AtomicInteger calls = new AtomicInteger();
    BuildingEvaluationRepository repository = repository(uri -> {
      calls.incrementAndGet();
      return RESPONSE;
    });

    assertTrue(repository.findByRsn(" ").getBuildings().isEmpty());
    assertTrue(repository.findByWard(null).getBuildings().isEmpty());
    assertEquals(0, calls.get());
  }

  @Test
  void fallsBackToBundledSnapshotWhenLiveRequestFails() {
    BuildingEvaluationRepository repository = repository(uri -> {
      throw new java.io.IOException("offline");
    });

    var result = repository.findByRsn("4153770");

    assertTrue(result.isFromCache());
    assertEquals(1, result.getBuildings().size());
    assertEquals("4153770", result.getBuildings().get(0).getRsn());
  }

  @Test
  void throwsCompareSpecificExceptionWhenLiveAndCachedSourcesFail() {
    BuildingEvaluationRepository repository = new BuildingEvaluationRepository(
        URI.create("https://example.test"), uri -> {
          throw new java.io.IOException("offline");
        }, "/data/not-present.json");

    assertThrows(EvaluationDataAccessException.class, () -> repository.findByRsn("123"));
  }

  @Test
  void malformedLiveResponseFallsBackToBundledSnapshot() {
    BuildingEvaluationRepository repository = repository(uri -> "not json");

    var result = repository.findByRsn("4153770");

    assertTrue(result.isFromCache());
    assertEquals(1, result.getBuildings().size());
    assertEquals("4153770", result.getBuildings().get(0).getRsn());
  }

  @Test
  void malformedCacheBecomesCompareSpecificException() {
    BuildingEvaluationRepository repository = new BuildingEvaluationRepository(
        URI.create("https://example.test"),
        uri -> "not json",
        "/data/malformed.json");

    assertThrows(EvaluationDataAccessException.class, () -> repository.findByRsn("123"));
  }

  private static BuildingEvaluationRepository repository(HttpTextFetcher fetcher) {
    return new BuildingEvaluationRepository(
        URI.create("https://example.test/api"), fetcher,
        BuildingEvaluationRepository.DEFAULT_RESOURCE);
  }
}
