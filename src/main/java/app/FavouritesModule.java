package app;

import data_access.load_favourites.SearchFavouriteBuildingLookup;
import data_access.save_favourite.JsonFavouriteRepository;
import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesPresenter;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import interface_adapter.remove_favourite.RemoveFavouriteController;
import interface_adapter.remove_favourite.RemoveFavouritePresenter;
import interface_adapter.remove_favourite.RemoveFavouriteViewModel;
import interface_adapter.save_favourite.SaveFavouriteController;
import interface_adapter.save_favourite.SaveFavouritePresenter;
import interface_adapter.save_favourite.SaveFavouriteViewModel;
import java.nio.file.Path;
import use_case.load_favourites.LoadFavouritesInteractor;
import use_case.remove_favourite.RemoveFavouriteInteractor;
import use_case.save_favourite.FavouriteRepository;
import use_case.save_favourite.SaveFavouriteInteractor;
import use_case.search.BuildingDataSource;

/**
 * Wires the Save, Load, and Remove Favourites use cases.
 */
public class FavouritesModule {

  private final SaveFavouriteController saveController;
  private final LoadFavouritesController loadController;
  private final RemoveFavouriteController removeController;

  private final SaveFavouriteViewModel saveViewModel;
  private final LoadFavouritesViewModel loadViewModel;
  private final RemoveFavouriteViewModel removeViewModel;

  /**
   * Creates the favourites module without building lookup.
   *
   * @param filePath the favourites JSON file path
   */
  public FavouritesModule(Path filePath) {
    this(filePath, null);
  }

  /**
   * Creates the favourites module with building lookup.
   *
   * @param filePath   the favourites JSON file path
   * @param dataSource the building data source
   */
  public FavouritesModule(Path filePath, BuildingDataSource dataSource) {
    FavouriteRepository repository = new JsonFavouriteRepository(filePath);

    // Save Favourite
    saveViewModel = new SaveFavouriteViewModel();
    SaveFavouritePresenter savePresenter =
        new SaveFavouritePresenter(saveViewModel);
    SaveFavouriteInteractor saveInteractor =
        new SaveFavouriteInteractor(repository, savePresenter);
    saveController = new SaveFavouriteController(saveInteractor);

    // Load Favourites
    loadViewModel = new LoadFavouritesViewModel();
    LoadFavouritesPresenter loadPresenter =
        new LoadFavouritesPresenter(loadViewModel);

    LoadFavouritesInteractor loadInteractor;
    if (dataSource != null) {
      loadInteractor = new LoadFavouritesInteractor(
          repository,
          loadPresenter,
          new SearchFavouriteBuildingLookup(dataSource));
    } else {
      loadInteractor = new LoadFavouritesInteractor(repository, loadPresenter);
    }

    loadController = new LoadFavouritesController(loadInteractor);

    // Remove Favourite
    removeViewModel = new RemoveFavouriteViewModel();
    RemoveFavouritePresenter removePresenter =
        new RemoveFavouritePresenter(removeViewModel);
    RemoveFavouriteInteractor removeInteractor =
        new RemoveFavouriteInteractor(repository, removePresenter);
    removeController = new RemoveFavouriteController(removeInteractor);
  }

  /**
   * Returns the save controller.
   *
   * @return the save controller
   */
  public SaveFavouriteController getSaveController() {
    return saveController;
  }

  /**
   * Returns the load controller.
   *
   * @return the load controller
   */
  public LoadFavouritesController getLoadController() {
    return loadController;
  }

  /**
   * Returns the remove controller.
   *
   * @return the remove controller
   */
  public RemoveFavouriteController getRemoveController() {
    return removeController;
  }

  /**
   * Returns the save view model.
   *
   * @return the save view model
   */
  public SaveFavouriteViewModel getSaveViewModel() {
    return saveViewModel;
  }

  /**
   * Returns the load view model.
   *
   * @return the load view model
   */
  public LoadFavouritesViewModel getLoadViewModel() {
    return loadViewModel;
  }

  /**
   * Returns the remove view model.
   *
   * @return the remove view model
   */
  public RemoveFavouriteViewModel getRemoveViewModel() {
    return removeViewModel;
  }
}
