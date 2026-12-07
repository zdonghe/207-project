package view;

import entity.Building;
import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesState;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import interface_adapter.remove_favourite.RemoveFavouriteController;
import interface_adapter.remove_favourite.RemoveFavouriteState;
import interface_adapter.remove_favourite.RemoveFavouriteViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Displays saved buildings and allows users to load or remove favourites.
 */
public final class FavouritesPanel extends JPanel implements Screen {
  private final LoadFavouritesController loadController;
  private final LoadFavouritesViewModel loadViewModel;
  private final RemoveFavouriteController removeController;
  private final RemoveFavouriteViewModel removeViewModel;

  private final DefaultTableModel tableModel = new DefaultTableModel(
      new String[] {"Building ID", "Address", "Ward", "Latest score", "Year"}, 0) {
    @Override
    public boolean isCellEditable(int row, int column) {
      return false;
    }
  };

  private final JTable table = new JTable(tableModel);
  private final JLabel statusLabel = new JLabel("Load your saved favourites.");
  private final JProgressBar progressBar = UiTheme.progressBar();
  private final JButton loadButton = UiTheme.primaryButton("Refresh");
  private final JButton removeButton = UiTheme.secondaryButton("Remove Favourite");

  /**
   * Creates the favourites panel.
   *
   * @param loadController controller for loading favourites
   * @param loadViewModel view model for loading favourites
   * @param removeController controller for removing favourites
   * @param removeViewModel view model for removing favourites
   */
  public FavouritesPanel(
      LoadFavouritesController loadController,
      LoadFavouritesViewModel loadViewModel,
      RemoveFavouriteController removeController,
      RemoveFavouriteViewModel removeViewModel) {
    this.loadController = loadController;
    this.loadViewModel = loadViewModel;
    this.removeController = removeController;
    this.removeViewModel = removeViewModel;

    setLayout(new BorderLayout(0, 14));
    setBackground(UiTheme.BACKGROUND);
    setBorder(BorderFactory.createEmptyBorder(
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING,
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING));
    add(UiTheme.pageHeader(
        "Favourites",
        "Saved buildings you can revisit."), BorderLayout.NORTH);

    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    sorter.setComparator(3, DisplayFormat.scoreComparator());
    table.setRowSorter(sorter);
    table.getSelectionModel().addListSelectionListener(event -> {
      if (!event.getValueIsAdjusting()) {
        removeButton.setEnabled(table.getSelectedRow() != -1);
      }
    });
    UiTheme.styleTable(table);
    UiTheme.rightAlignColumns(table, 3, 4);
    UiTheme.sizeColumns(table, 110, 280, 230, 120, 80);
    removeButton.setEnabled(false);

    JScrollPane scrollPane = new JScrollPane(table);
    scrollPane.setBorder(BorderFactory.createEmptyBorder());
    JPanel tableCard = UiTheme.card(new BorderLayout(0, 10));
    tableCard.add(buildToolbar(), BorderLayout.NORTH);
    tableCard.add(scrollPane, BorderLayout.CENTER);
    add(tableCard, BorderLayout.CENTER);

    loadButton.addActionListener(event -> loadFavourites(null));
    removeButton.addActionListener(event -> removeSelectedFavourite());
  }

  private JPanel buildToolbar() {
    JPanel bar = new JPanel(new BorderLayout(12, 0));
    bar.setOpaque(false);
    bar.add(UiTheme.statusPanel(statusLabel, progressBar), BorderLayout.CENTER);

    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    actions.setOpaque(false);
    actions.add(loadButton);
    actions.add(removeButton);
    bar.add(actions, BorderLayout.EAST);
    return bar;
  }

  /** Loads the saved favourites when the screen is shown. */
  @Override
  public void onShown() {
    loadFavourites(null);
  }

  private void loadFavourites(String successMessage) {
    loadButton.setEnabled(false);
    removeButton.setEnabled(false);
    statusLabel.setText("Loading favourites...");
    progressBar.setVisible(true);

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        loadController.execute();
        return null;
      }

      @Override
      protected void done() {
        loadButton.setEnabled(true);
        progressBar.setVisible(false);

        try {
          get();
          LoadFavouritesState state = loadViewModel.getState();

          if (state.isSuccess()) {
            render(state);
            statusLabel.setText(successMessage == null ? state.getMessage() : successMessage);
          } else {
            statusLabel.setText(state.getMessage());
          }
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
          statusLabel.setText("Loading was interrupted.");
        } catch (ExecutionException exception) {
          statusLabel.setText("Unable to load favourites.");
        }
        removeButton.setEnabled(table.getSelectedRow() != -1);
      }
    }.execute();
  }

  private void removeSelectedFavourite() {
    int selectedRow = table.getSelectedRow();
    if (selectedRow == -1) {
      statusLabel.setText("Please select a favourite to remove.");
      return;
    }

    int modelRow = table.convertRowIndexToModel(selectedRow);
    final String rsn = tableModel.getValueAt(modelRow, 0).toString();
    removeButton.setEnabled(false);
    statusLabel.setText("Removing favourite...");
    progressBar.setVisible(true);

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        removeController.execute(rsn);
        return null;
      }

      @Override
      protected void done() {
        String successMessage = null;
        try {
          get();
          RemoveFavouriteState state = removeViewModel.getState();
          if (state.isSuccess()) {
            successMessage = state.getMessage();
          } else {
            statusLabel.setText(state.getMessage());
          }
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
          statusLabel.setText("Removal was interrupted.");
        } catch (ExecutionException exception) {
          statusLabel.setText("Unable to remove favourite.");
        }
        progressBar.setVisible(false);
        if (successMessage == null) {
          removeButton.setEnabled(table.getSelectedRow() != -1);
        } else {
          loadFavourites(successMessage);
        }
      }
    }.execute();
  }

  private void render(LoadFavouritesState state) {
    tableModel.setRowCount(0);
    Map<String, Building> buildingsByRsn = new HashMap<>();
    for (Building building : state.getBuildings()) {
      buildingsByRsn.put(building.getRsn(), building);
    }

    for (String rsn : state.getFavourites()) {
      Building building = buildingsByRsn.get(rsn);
      if (building == null) {
        tableModel.addRow(new Object[] {rsn, "Details unavailable", "-", "-", "-"});
      } else {
        String year = building.getLatestEvaluation()
            .map(evaluation -> String.valueOf(evaluation.getYear()))
            .orElse("-");
        String score = building.getLatestEvaluation()
            .map(evaluation -> evaluation.getCurrentScore())
            .map(value -> value + "/100")
            .orElse("N/A");
        tableModel.addRow(new Object[] {
            rsn,
            building.getAddress(),
            wardLabel(building),
            score,
            year});
      }
    }
  }

  private static String wardLabel(Building building) {
    String ward = String.valueOf(building.getWard());
    String wardName = building.getWardName();
    if (wardName == null || wardName.isBlank()) {
      return ward;
    }
    return ward + " - " + wardName;
  }
}
