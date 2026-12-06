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
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Displays saved buildings and allows users to load or remove favourites.
 */
public class FavouritesPanel extends JPanel {

  private final LoadFavouritesController loadController;
  private final LoadFavouritesViewModel loadViewModel;
  private final RemoveFavouriteController removeController;
  private final RemoveFavouriteViewModel removeViewModel;

  private final DefaultTableModel tableModel = new DefaultTableModel(
      new String[]{
          "Building ID", "Address", "Ward", "Latest Score", "Year"
      }, 0) {
    @Override
    public boolean isCellEditable(int row, int column) {
      return false;
    }
  };

  private final JTable table = new JTable(tableModel);
  private final JLabel statusLabel = new JLabel("Load your saved favourites.");
  private final JButton loadButton = new JButton("Refresh");
  private final JButton removeButton = new JButton("Remove Favourite");

  /**
   * Creates the favourites panel.
   *
   * @param loadController   controller for loading favourites
   * @param loadViewModel    view model for loading favourites
   * @param removeController controller for removing favourites
   * @param removeViewModel  view model for removing favourites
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

    setLayout(new BorderLayout());

    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

    TableRowSorter<DefaultTableModel> sorter =
        new TableRowSorter<>(tableModel);
    sorter.setComparator(3, DisplayFormat.scoreComparator());
    table.setRowSorter(sorter);

    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    buttonPanel.add(loadButton);
    buttonPanel.add(removeButton);

    add(buttonPanel, BorderLayout.NORTH);
    add(new JScrollPane(table), BorderLayout.CENTER);
    add(statusLabel, BorderLayout.SOUTH);

    loadButton.addActionListener(event -> loadFavourites(null));
    removeButton.addActionListener(event -> removeSelectedFavourite());
    addComponentListener(new ComponentAdapter() {
      @Override
      public void componentShown(ComponentEvent event) {
        loadFavourites(null);
      }
    });
  }

  private void loadFavourites(String successMessage) {
    loadButton.setEnabled(false);
    statusLabel.setText("Loading favourites...");

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        loadController.execute();
        return null;
      }

      @Override
      protected void done() {
        loadButton.setEnabled(true);

        try {
          get();

          LoadFavouritesState state = loadViewModel.getState();

          if (state.isSuccess()) {
            render(state);

            if (successMessage != null) {
              statusLabel.setText(successMessage);
            } else {
              statusLabel.setText(state.getMessage());
            }
          } else {
            statusLabel.setText(state.getMessage());
          }
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
          statusLabel.setText("Loading was interrupted.");
        } catch (ExecutionException exception) {
          statusLabel.setText("Unable to load favourites.");
        }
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
    String rsn = tableModel.getValueAt(modelRow, 0).toString();

    removeButton.setEnabled(false);
    statusLabel.setText("Removing favourite...");

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        removeController.execute(rsn);
        return null;
      }

      @Override
      protected void done() {
        removeButton.setEnabled(true);

        try {
          get();

          RemoveFavouriteState state = removeViewModel.getState();

          if (state.isSuccess()) {
            loadFavourites(state.getMessage());
          } else {
            statusLabel.setText(state.getMessage());
          }
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
          statusLabel.setText("Removal was interrupted.");
        } catch (ExecutionException exception) {
          statusLabel.setText("Unable to remove favourite.");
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
        tableModel.addRow(new Object[]{
            rsn, "Details unavailable", "-", "-", "-"
        });
      } else {
        String year = building.getLatestEvaluation()
            .map(evaluation -> String.valueOf(evaluation.getYear()))
            .orElse("-");

        String score = building.getLatestEvaluation()
            .map(evaluation -> evaluation.getCurrentScore())
            .map(value -> value + "/100")
            .orElse("N/A");

        tableModel.addRow(new Object[]{
            rsn,
            building.getAddress(),
            wardLabel(building),
            score,
            year
        });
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
