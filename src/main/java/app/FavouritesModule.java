package app;

import data_access.save_favourite.JsonFavouriteRepository;
import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesPresenter;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import interface_adapter.save_favourite.SaveFavouriteController;
import interface_adapter.save_favourite.SaveFavouritePresenter;
import interface_adapter.save_favourite.SaveFavouriteViewModel;
import java.nio.file.Path;
import use_case.load_favourites.LoadFavouritesInteractor;
import use_case.save_favourite.FavouriteRepository;
import use_case.save_favourite.SaveFavouriteInteractor;
import data_access.load_favourites.SearchFavouriteBuildingLookup;
import use_case.search.BuildingDataSource;


/** Connects the Save and Load Favourites use cases. */
public class FavouritesModule {

    private final SaveFavouriteController saveController;
    private final LoadFavouritesController loadController;
    private final SaveFavouriteViewModel saveViewModel;
    private final LoadFavouritesViewModel loadViewModel;

    public FavouritesModule(Path filePath) {
        this(filePath, null);
    }
    //** Creates favourites components with access to building details. */
    public FavouritesModule(Path filePath, BuildingDataSource dataSource) {
        FavouriteRepository repository =
                new JsonFavouriteRepository(filePath);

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

        if (dataSource == null) {
            loadInteractor = new LoadFavouritesInteractor(
                    repository, loadPresenter);
        } else {
            loadInteractor = new LoadFavouritesInteractor(
                    repository,
                    loadPresenter,
                    new SearchFavouriteBuildingLookup(dataSource));
        }

        loadController = new LoadFavouritesController(loadInteractor);
    }

    public SaveFavouriteController getSaveController() {
        return saveController;
    }

    public LoadFavouritesController getLoadController() {
        return loadController;
    }

    public SaveFavouriteViewModel getSaveViewModel() {
        return saveViewModel;
    }

    public LoadFavouritesViewModel getLoadViewModel() {
        return loadViewModel;
    }
}

