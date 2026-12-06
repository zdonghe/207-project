package view;

import interface_adapter.save_favourite.SaveFavouriteController;
import interface_adapter.save_favourite.SaveFavouriteState;
import interface_adapter.save_favourite.SaveFavouriteViewModel;
import interface_adapter.search.SearchController;
import interface_adapter.search.SearchRow;
import interface_adapter.search.SearchState;
import interface_adapter.search.SearchViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Search screen: query field, result table, and status message. */
public final class SearchView extends JPanel {
  private final SearchController controller;
  private final SearchViewModel viewModel;
  private final JTextField queryField = new JTextField(26);
  private final JButton searchButton = new JButton("Search");
  private final JLabel statusLabel = new JLabel("Enter an address, ward, or building ID.");
  private final DefaultTableModel tableModel = new DefaultTableModel(
      new String[] {"Building ID", "Address", "Ward", "Latest score", "Year"}, 0);
  private final JTable table = new JTable(tableModel);
  private boolean searching;
  private final SaveFavouriteController saveController;
  private final JButton saveButton = new JButton("Save Favourite");

  /** Creates the search screen. */
  public SearchView(
          SearchController controller,
          SearchViewModel viewModel,
          SaveFavouriteController saveController,
          SaveFavouriteViewModel saveViewModel) {
    this.controller = controller;
    this.viewModel = viewModel;
    this.saveController = saveController;

    saveButton.addActionListener(event -> saveSelectedFavourite());

    saveViewModel.addPropertyChangeListener(event -> {
      if ("state".equals(event.getPropertyName())) {
        SaveFavouriteState state =
                (SaveFavouriteState) event.getNewValue();
        SwingUtilities.invokeLater(
                () -> statusLabel.setText(state.getMessage()));
      }
    });

    setLayout(new BorderLayout(10, 10));
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildQueryBar(), BorderLayout.NORTH);
    add(buildTable(), BorderLayout.CENTER);
    add(buildSouthPanel(), BorderLayout.SOUTH);

    searchButton.addActionListener(event -> runSearch());
    queryField.addActionListener(event -> runSearch());
    viewModel.addPropertyChangeListener(event -> {
      if ("state".equals(event.getPropertyName())) {
        SearchState state = (SearchState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  private void saveSelectedFavourite() {
    int selectedRow = table.getSelectedRow();

    if (selectedRow == -1) {
      statusLabel.setText("Please select a building first.");
      return;
    }

    int modelRow = table.convertRowIndexToModel(selectedRow);
    String rsn = tableModel.getValueAt(modelRow, 0).toString();

    saveController.execute(rsn);
  }

  private JPanel buildQueryBar() {
    JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    bar.add(new JLabel("Address, ward, or building ID:"));
    bar.add(queryField);
    bar.add(searchButton);
    return bar;
  }

  private JPanel buildSouthPanel() {
    JPanel southPanel = new JPanel(new BorderLayout());
    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));

    saveButton.setVisible(false);
    actions.add(saveButton);
    southPanel.add(statusLabel, BorderLayout.CENTER);
    southPanel.add(actions, BorderLayout.EAST);
    return southPanel;
  }

  private JScrollPane buildTable() {
    TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    sorter.setComparator(3, DisplayFormat.scoreComparator());
    table.setRowSorter(sorter);
    table.setFillsViewportHeight(true);
    table.setRowHeight(24);
    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    table.getSelectionModel().addListSelectionListener(event -> {
      if (!event.getValueIsAdjusting()) {
        saveButton.setVisible(table.getSelectedRow() != -1);
      }
    });
    table.setDefaultEditor(Object.class, null);
    table.getTableHeader().setReorderingAllowed(false);
    return new JScrollPane(table);
  }

  private void runSearch() {
    if (searching) {
      return;
    }
    final String query = queryField.getText();
    saveButton.setVisible(false);
    searching = true;
    searchButton.setEnabled(false);
    queryField.setEnabled(false);
    statusLabel.setText("Searching...");
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.search(query);
        return null;
      }

      @Override
      protected void done() {
        searching = false;
        searchButton.setEnabled(true);
        queryField.setEnabled(true);
        queryField.requestFocusInWindow();
        try {
          get();
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException ex) {
          render(new SearchState(
              List.of(), "The search failed unexpectedly. Try again."));
        }
      }
    }.execute();
  }

  private void render(SearchState state) {
    statusLabel.setText(state.getMessage());
    tableModel.setRowCount(0);
    saveButton.setVisible(false);
    for (SearchRow row : state.getRows()) {
      tableModel.addRow(new Object[] {
          row.getRsn(),
          row.getAddress(),
          wardLabel(row),
          DisplayFormat.score(row.getLatestScore()),
          DisplayFormat.text(row.getEvaluationYear())});
    }
  }

  private static String wardLabel(SearchRow row) {
    if (row.getWardName().isBlank()) {
      return row.getWard();
    }
    return row.getWard() + " - " + row.getWardName();
  }
}
