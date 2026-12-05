package interface_adapter.load_favourites;

import java.util.ArrayList;
import java.util.List;
import entity.Building;

/**
 * Represents the current state of the Load Favourites use case.
 * Stores the list of saved building RSNs and information
 * needed by the GUI.
 */
public class LoadFavouritesState {

    private List<String> favourites = new ArrayList<>();
    private String message = "";
    private boolean success;
    private List<Building> buildings = List.of();

    /**
     * Returns the list of saved favourite building RSNs.
     *
     * @return a copy of the favourites list
     */
    public List<String> getFavourites() {
        return new ArrayList<>(favourites);
    }

    /**
     * Updates the list of saved favourite buildings.
     *
     * @param favourites the list of saved building RSNs
     */
    public void setFavourites(List<String> favourites) {
        this.favourites = new ArrayList<>(favourites);
    }

    /**
     * Returns the current status message.
     *
     * @return the message displayed to the user
     */
    public String getMessage() {
        return message;
    }

    /**
     * Updates the status message.
     *
     * @param message the new status message
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Returns whether loading favourites succeeded.
     *
     * @return true if successful, false otherwise
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Updates the success status.
     *
     * @param success whether loading succeeded
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }

    /** Returns the retrieved details of saved buildings. */
    public List<Building> getBuildings() {
        return buildings;
    }

    /** Updates the retrieved building details. */
    public void setBuildings(List<Building> buildings) {
        this.buildings = List.copyOf(buildings);
    }

}
