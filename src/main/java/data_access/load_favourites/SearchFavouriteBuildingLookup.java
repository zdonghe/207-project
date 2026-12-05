package data_access.load_favourites;

import entity.Building;
import java.util.Optional;
import use_case.load_favourites.FavouriteBuildingLookup;
import use_case.search.BuildingDataSource;
import use_case.search.BuildingSearchResult;

/** Looks up saved buildings using the existing Search data source. */
public final class SearchFavouriteBuildingLookup
        implements FavouriteBuildingLookup {

    private final BuildingDataSource dataSource;

    /** Creates the lookup using the Search data source. */
    public SearchFavouriteBuildingLookup(BuildingDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<Building> findByRsn(String rsn) {
        if (rsn == null || rsn.isBlank()) {
            return Optional.empty();
        }

        String normalizedRsn = rsn.trim();

        BuildingSearchResult result = dataSource.search(normalizedRsn);

        return result.getBuildings().stream()
                .filter(building -> normalizedRsn.equals(building.getRsn()))
                .findFirst();
    }
}
