package app;

import data_access.CachedBuildingRepository;
import data_access.CkanApiClient;
import data_access.FallbackBuildingDataSource;
import interface_adapter.search.SearchController;
import interface_adapter.search.SearchPresenter;
import interface_adapter.search.SearchViewModel;
import java.nio.file.Path;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import use_case.search.BuildingDataSource;
import use_case.search.SearchInteractor;
import view.FavouritesPanel;
import view.MainFrame;
import view.SearchView;

/** Composition root that wires data sources, use cases, presenters, and views. */
public final class AppBuilder {
  /** Builds the search screen and shows the main window. */
  public MainFrame build() {
    applySystemLookAndFeel();
    BuildingDataSource dataSource = new FallbackBuildingDataSource(
        new CkanApiClient(), new CachedBuildingRepository());

    SearchViewModel viewModel = new SearchViewModel();
    SearchPresenter presenter = new SearchPresenter(viewModel);
    SearchInteractor interactor = new SearchInteractor(dataSource, presenter);
    SearchController controller = new SearchController(interactor);
    FavouritesModule favourites =
            new FavouritesModule(
                    Path.of("favourites.json"),
                    dataSource);
    SearchView searchView = new SearchView(
            controller,
            viewModel,
            favourites.getSaveController(),
            favourites.getSaveViewModel());

    FavouritesPanel favouritesPanel = new FavouritesPanel(
        favourites.getLoadController(),
        favourites.getLoadViewModel(),
        favourites.getRemoveController(),
        favourites.getRemoveViewModel());


    MainFrame frame = new MainFrame();
    frame.addCard("search", "Search", searchView);
    frame.addCard("favourites", "Favourites", favouritesPanel);
    frame.showCard("search");
    frame.setVisible(true);
    return frame;
  }

  private static void applySystemLookAndFeel() {
    try {
      UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
    } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
      System.err.println("Using the default look and feel: " + ex.getMessage());
    }
  }
}
