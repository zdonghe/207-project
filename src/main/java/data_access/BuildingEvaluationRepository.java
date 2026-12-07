package data_access;

import entity.Building;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import use_case.compare.BuildingLookupResult;
import use_case.compare.EvaluationDataAccessException;
import use_case.compare.EvaluationRepository;
import use_case.search.BuildingDataAccessException;

/**
 * Retrieves evaluation histories directly for the Compare use case.
 *
 * <p>This repository deliberately exposes domain-oriented RSN and ward lookups rather than
 * depending on the Search use case's query/result abstractions. Each lookup tries the live CKAN
 * dataset first and falls back to the bundled snapshot if the live request or response fails.
 */
public final class BuildingEvaluationRepository implements EvaluationRepository {
  /** City of Toronto CKAN datastore search endpoint. */
  public static final URI DEFAULT_ENDPOINT = URI.create(
      "https://ckan0.cf.opendata.inter.prod-toronto.ca/api/3/action/datastore_search");

  /** Bundled offline snapshot used when CKAN cannot be reached. */
  public static final String DEFAULT_RESOURCE = "/data/balliol-buildings.json";

  private static final String RESOURCE_ID = "244f7a02-da5c-425b-b55f-fbdd133dd732";
  private static final int RESULT_LIMIT = 10000;

  private final URI endpoint;
  private final HttpTextFetcher fetcher;
  private final String resourcePath;
  private final CkanBuildingMapper mapper = new CkanBuildingMapper();

  /** Creates a repository using the live Toronto API and bundled offline snapshot. */
  public BuildingEvaluationRepository() {
    this(DEFAULT_ENDPOINT, new JdkHttpTextFetcher(), DEFAULT_RESOURCE);
  }

  /** Constructor for deterministic tests. */
  BuildingEvaluationRepository(URI endpoint, HttpTextFetcher fetcher, String resourcePath) {
    this.endpoint = endpoint;
    this.fetcher = fetcher;
    this.resourcePath = resourcePath;
  }

  @Override
  public BuildingLookupResult findByRsn(String rsn) {
    String key = rsn == null ? "" : rsn.trim();
    if (key.isBlank()) {
      return new BuildingLookupResult(List.of(), false, false);
    }
    return lookup(key, building -> building.getRsn().equalsIgnoreCase(key));
  }

  @Override
  public BuildingLookupResult findByWard(String ward) {
    String key = ward == null ? "" : ward.trim();
    if (key.isBlank()) {
      return new BuildingLookupResult(List.of(), false, false);
    }
    String normalizedWard = normalize(key);
    return lookup(key, building -> normalize(building.getWard()).equals(normalizedWard));
  }

  private BuildingLookupResult lookup(String query,
      java.util.function.Predicate<Building> exactMatch) {
    try {
      String json = fetcher.get(buildUri(query));
      CkanSearchPage page = mapper.parse(json);
      List<Building> matches = page.getBuildings().stream()
          .filter(exactMatch)
          .collect(Collectors.toList());
      return new BuildingLookupResult(matches, false, page.getTotalRecords() > RESULT_LIMIT);
    } catch (IOException ex) {
      return loadCached(exactMatch, ex);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return loadCached(exactMatch, ex);
    } catch (BuildingDataAccessException ex) {
      return loadCached(exactMatch, ex);
    }
  }

  private BuildingLookupResult loadCached(
      java.util.function.Predicate<Building> exactMatch, Exception liveFailure) {
    try (InputStream input = BuildingEvaluationRepository.class
        .getResourceAsStream(resourcePath)) {
      if (input == null) {
        throw new IOException("Cached building data is missing: " + resourcePath);
      }
      String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
      List<Building> matches = mapper.map(json).stream()
          .filter(exactMatch)
          .collect(Collectors.toList());
      return new BuildingLookupResult(matches, true, false);
    } catch (IOException | BuildingDataAccessException cacheFailure) {
      cacheFailure.addSuppressed(liveFailure);
      throw new EvaluationDataAccessException(
          "Could not retrieve building evaluation data from the live API or local cache.",
          cacheFailure);
    }
  }

  private URI buildUri(String query) {
    String separator = endpoint.toString().contains("?") ? "&" : "?";
    return URI.create(endpoint
        + separator
        + "resource_id=" + RESOURCE_ID
        + "&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
        + "&limit=" + RESULT_LIMIT);
  }

  private static String normalize(String value) {
    if (value == null) {
      return "";
    }
    return value.toUpperCase(Locale.ROOT)
        .replace("'", "")
        .replace("’", "")
        .replaceAll("[^A-Z0-9 ]", " ")
        .replaceAll("\\s+", " ")
        .trim();
  }
}
