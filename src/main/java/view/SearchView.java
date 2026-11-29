package view;

import interface_adapter.search.SearchController;
import interface_adapter.search.SearchRow;
import interface_adapter.search.SearchState;
import interface_adapter.search.SearchViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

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

  /** Creates the search screen. */
  public SearchView(SearchController controller, SearchViewModel viewModel) {
    this.controller = controller;
    this.viewModel = viewModel;

    setLayout(new BorderLayout(10, 10));
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildQueryBar(), BorderLayout.NORTH);
    add(buildTable(), BorderLayout.CENTER);
    add(statusLabel, BorderLayout.SOUTH);

    searchButton.addActionListener(event -> runSearch());
    queryField.addActionListener(event -> runSearch());
    viewModel.addPropertyChangeListener(event -> {
      if ("state".equals(event.getPropertyName())) {
        render(viewModel.getState());
      }
    });
  }

  private JPanel buildQueryBar() {
    JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    bar.add(new JLabel("Address, ward, or building ID:"));
    bar.add(queryField);
    bar.add(searchButton);
    return bar;
  }

  private JScrollPane buildTable() {
    table.setAutoCreateRowSorter(true);
    table.setFillsViewportHeight(true);
    table.setRowHeight(24);
    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    table.setDefaultEditor(Object.class, null);
    table.getTableHeader().setReorderingAllowed(false);
    return new JScrollPane(table);
  }

  private void runSearch() {
    controller.search(queryField.getText());
  }

  private void render(SearchState state) {
    statusLabel.setText(state.getMessage());
    tableModel.setRowCount(0);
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
