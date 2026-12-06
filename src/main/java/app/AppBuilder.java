package app;

import data_access.CachedBuildingRepository;
import data_access.CkanApiClient;
import data_access.FallbackBuildingDataSource;
import interface_adapter.search.SearchController;
import interface_adapter.search.SearchPresenter;
import interface_adapter.search.SearchViewModel;
import java.nio.file.Path;
import interface_adapter.view_history.HistoryController;
import interface_adapter.view_history.HistoryPresenter;
import interface_adapter.view_history.HistoryViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import use_case.search.BuildingDataSource;
import use_case.search.SearchInteractor;
import view.FavouritesPanel;
import use_case.view_history.HistoryInteractor;
import view.HistoryView;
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


    HistoryViewModel historyViewModel = new HistoryViewModel();
    HistoryPresenter historyPresenter = new HistoryPresenter(historyViewModel);
    HistoryInteractor historyInteractor = new HistoryInteractor(dataSource, historyPresenter);
    HistoryView historyView =
        new HistoryView(new HistoryController(historyInteractor), historyViewModel);

    MainFrame frame = new MainFrame();
    openOnDoubleClick(searchView, rsn -> {
      historyView.showBuilding(rsn);
      frame.showCard("history");
    });
    frame.addCard("search", "Search", searchView);
    frame.addCard("favourites", "Favourites", favouritesPanel);
    frame.addCard("history", "Building history", historyView);
    frame.showCard("search");
    frame.setVisible(true);
    return frame;
  }

  /**
   * Opens a building's history when its row in the search results table is double-clicked.
   *
   * <p>The table's first column is the building ID. This listens from outside so the search
   * screen itself does not need to know about the history screen.
   */
  private static void openOnDoubleClick(Container searchScreen, Consumer<String> onOpen) {
    JTable table = findTable(searchScreen);
    if (table == null) {
      return;
    }
    table.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        int viewRow = table.getSelectedRow();
        if (event.getClickCount() == 2 && viewRow >= 0) {
          int modelRow = table.convertRowIndexToModel(viewRow);
          onOpen.accept(String.valueOf(table.getModel().getValueAt(modelRow, 0)));
        }
      }
    });
  }

  private static JTable findTable(Container container) {
    for (Component child : container.getComponents()) {
      if (child instanceof JTable) {
        return (JTable) child;
      }
      if (child instanceof Container) {
        JTable found = findTable((Container) child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static void applySystemLookAndFeel() {
    try {
      UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
    } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
      System.err.println("Using the default look and feel: " + ex.getMessage());
    }
  }
}
