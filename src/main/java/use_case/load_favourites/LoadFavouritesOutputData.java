package use_case.load_favourites;

import java.util.ArrayList;
import java.util.List;

/**
 * The output data for the Load Favourites use case.
 * Contains the registration numbers of all saved buildings.
 */
public class LoadFavouritesOutputData {

    private final List<String> favourites;

    /**
     * Constructs the output data containing saved favourites.
     *
     * @param favourites the list of saved building RSNs
     */
    public LoadFavouritesOutputData(List<String> favourites) {
        // Create a copy so external changes cannot affect this list.
        this.favourites = new ArrayList<>(favourites);
    }

    /**
     * Returns the saved building registration numbers.
     *
     * @return a copy of the saved favourites list
     */
    public List<String> getFavourites() {
        return new ArrayList<>(favourites);
    }
}
