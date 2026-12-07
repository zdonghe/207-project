package app;

import data_access.BuildingEvaluationRepository;
import data_access.CachedBuildingRepository;
import data_access.CkanApiClient;
import data_access.CkanRegistrationClient;
import data_access.FallbackBuildingDataSource;
import interface_adapter.compare.CompareController;
import interface_adapter.compare.ComparePresenter;
import interface_adapter.compare.CompareViewModel;
import interface_adapter.search.SearchController;
import interface_adapter.search.SearchPresenter;
import interface_adapter.search.SearchViewModel;
import interface_adapter.view_history.HistoryController;
import interface_adapter.view_history.HistoryPresenter;
import interface_adapter.view_history.HistoryViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.swing.JTable;
import use_case.compare.CompareInteractor;
import use_case.search.BuildingDataSource;
import use_case.search.SearchInteractor;
import use_case.view_history.HistoryInteractor;
import view.CompareView;
import view.FavouritesPanel;
import view.HistoryView;
import view.HomeView;
import view.MainFrame;
import view.SearchView;
import view.UiTheme;

/** Composition root that wires data sources, use cases, presenters, and views. */
public final class AppBuilder {
    /** Builds the application shell and shows the main window. */
    public MainFrame build() {
        UiTheme.install();
        BuildingDataSource dataSource = new FallbackBuildingDataSource(
                new CkanApiClient(), new CachedBuildingRepository());

        SearchViewModel viewModel = new SearchViewModel();
        SearchPresenter presenter = new SearchPresenter(viewModel);
        SearchInteractor interactor = new SearchInteractor(dataSource, presenter);
        SearchController controller = new SearchController(interactor);
        FavouritesModule favourites = new FavouritesModule(Path.of("favourites.json"), dataSource);

        FavouritesPanel favouritesPanel = new FavouritesPanel(
                favourites.getLoadController(),
                favourites.getLoadViewModel(),
                favourites.getRemoveController(),
                favourites.getRemoveViewModel());

        HistoryViewModel historyViewModel = new HistoryViewModel();
        HistoryPresenter historyPresenter = new HistoryPresenter(historyViewModel);
        HistoryInteractor historyInteractor =
                new HistoryInteractor(dataSource, new CkanRegistrationClient(), historyPresenter);
        CompareViewModel compareViewModel = new CompareViewModel();
        ComparePresenter comparePresenter = new ComparePresenter(compareViewModel);
        CompareInteractor compareInteractor = new CompareInteractor(
                new BuildingEvaluationRepository(), comparePresenter);
        CompareController compareController = new CompareController(compareInteractor);
        CompareView compareView = new CompareView(compareController, compareViewModel);

        MainFrame frame = new MainFrame();
        HistoryView historyView = new HistoryView(
                new HistoryController(historyInteractor), historyViewModel, (firstRsn, secondRsn) -> {
            compareView.compare(firstRsn, secondRsn);
            frame.showCard("compare");
        });
        Consumer<String> openHistory = rsn -> {
            historyView.showBuilding(rsn);
            frame.showCard("history");
        };
        SearchView searchView = new SearchView(
                controller,
                viewModel,
                favourites.getSaveController(),
                favourites.getSaveViewModel(),
                openHistory);
        HomeView homeView = new HomeView(frame::showCard, query -> {
            frame.showCard("search");
            searchView.search(query);
        });
        openOnDoubleClick(favouritesPanel, openHistory);
        frame.addCard("home", "Home", homeView);
        frame.addCard("search", "Search", searchView);
        frame.addCard("favourites", "Favourites", favouritesPanel);
        frame.addCard("history", "History", historyView);
        frame.addCard("compare", "Compare buildings", compareView);
        frame.setVisible(true);
        frame.showCard("home");
        return frame;
    }

    /**
     * Opens a building's history when a row in a screen's table is double-clicked.
     *
     * <p>The table's first column must be the building ID, as in the search results and the
     * favourites list. This listens from outside so those screens do not need to know about the
     * history screen.
     */
    private static void openOnDoubleClick(Container screen, Consumer<String> onOpen) {
        JTable table = findTable(screen);
        if (table == null) {
            return;
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int viewRow = table.rowAtPoint(event.getPoint());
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
}
