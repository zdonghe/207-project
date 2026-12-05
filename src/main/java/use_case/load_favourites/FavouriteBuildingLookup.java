package use_case.load_favourites;

import entity.Building;
import java.util.Optional;

/** Retrieves building details for saved favourites. */
public interface FavouriteBuildingLookup {

    /**
     * Finds a building using its exact RSN.
     *
     * @param rsn the saved building ID
     * @return the building, if found
     */
    Optional<Building> findByRsn(String rsn);
}
