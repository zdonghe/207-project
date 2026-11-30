package data_access;

import entity.Building;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingMatcher;
import use_case.search.BuildingSearchResult;

/** Searches the live City of Toronto CKAN datastore. */
public final class CkanApiClient implements BuildingDataSource {
  /** CKAN datastore search endpoint. */
  public static final URI DEFAULT_ENDPOINT =
      URI.create("https://ckan0.cf.opendata.inter.prod-toronto.ca/api/3/action/datastore_search");

  private static final String EVALUATION_RESOURCE_ID =
      "244f7a02-da5c-425b-b55f-fbdd133dd732";
  private static final int RESULT_LIMIT = 10000;

  private final URI endpoint;
  private final HttpTextFetcher fetcher;
  private final CkanBuildingMapper mapper = new CkanBuildingMapper();

  /** Creates a client for the live evaluation dataset. */
  public CkanApiClient() {
    this(DEFAULT_ENDPOINT, new JdkHttpTextFetcher());
  }

  CkanApiClient(URI endpoint, HttpTextFetcher fetcher) {
    this.endpoint = endpoint;
    this.fetcher = fetcher;
  }

  @Override
  public BuildingSearchResult search(String query) {
    String trimmed = query == null ? "" : query.trim();
    if (trimmed.isBlank()) {
      return new BuildingSearchResult(List.of(), false);
    }
    String json;
    try {
      json = fetcher.get(buildUri(BuildingMatcher.ckanQuery(trimmed)));
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new BuildingDataAccessException("The building data request was interrupted.", ex);
    } catch (IOException ex) {
      throw new BuildingDataAccessException("Could not reach the building data service.", ex);
    }
    CkanSearchPage page = mapper.parse(json);
    List<Building> buildings = page.getBuildings().stream()
        .filter(building -> BuildingMatcher.matches(building, trimmed))
        .collect(Collectors.toList());
    boolean truncated = page.getTotalRecords() > RESULT_LIMIT;
    return new BuildingSearchResult(buildings, false, truncated);
  }

  private URI buildUri(String query) {
    String separator = endpoint.toString().contains("?") ? "&" : "?";
    return URI.create(endpoint
        + separator
        + "resource_id=" + EVALUATION_RESOURCE_ID
        + "&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
        + "&limit=" + RESULT_LIMIT);
  }
}
