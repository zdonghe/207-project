package data_access;

import entity.Building;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import use_case.search.BuildingDataAccessException;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Searches a bundled CKAN snapshot when live data is unavailable. */
public final class CachedBuildingRepository implements BuildingDataSource {
  /** Classpath location of the bundled CKAN snapshot. */
  public static final String DEFAULT_RESOURCE = "/data/balliol-buildings.json";

  private final String resourcePath;
  private final CkanBuildingMapper mapper = new CkanBuildingMapper();
  private List<Building> buildings;

  /** Creates a repository backed by the bundled BALLIOL snapshot. */
  public CachedBuildingRepository() {
    this(DEFAULT_RESOURCE);
  }

  /** Creates a repository backed by a classpath JSON resource. */
  public CachedBuildingRepository(String resourcePath) {
    this.resourcePath = resourcePath;
  }

  @Override
  public BuildingSearchResult search(String query) {
    String trimmed = query == null ? "" : query.trim();
    if (trimmed.isBlank()) {
      return new BuildingSearchResult(List.of(), true);
    }
    String needle = trimmed.toUpperCase(Locale.ROOT);
    List<Building> matches = loadBuildings().stream()
        .filter(building -> building.getRsn().equals(trimmed)
            || building.getAddress().toUpperCase(Locale.ROOT).contains(needle)
            || building.getWard().toUpperCase(Locale.ROOT).contains(needle)
            || building.getWardName().toUpperCase(Locale.ROOT).contains(needle))
        .collect(Collectors.toList());
    return new BuildingSearchResult(matches, true);
  }

  private List<Building> loadBuildings() {
    if (buildings == null) {
      buildings = mapper.map(readResource());
    }
    return buildings;
  }

  private String readResource() {
    try (InputStream input = CachedBuildingRepository.class.getResourceAsStream(resourcePath)) {
      if (input == null) {
        throw new BuildingDataAccessException(
            "Cached building data is missing: " + resourcePath);
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException ex) {
      throw new BuildingDataAccessException("Could not read cached building data.", ex);
    }
  }
}
