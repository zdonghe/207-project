package view;

import interface_adapter.view_history.HistoryController;
import interface_adapter.view_history.HistoryState;
import interface_adapter.view_history.HistoryViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Building history screen: profile, score history, deficiencies, and changes since last time.
 */
public final class HistoryView extends JPanel {
  private static final String PLACEHOLDER =
      "Enter a building ID (shown in the Search table) to see its evaluation history.";
  private static final int TABLE_HEIGHT = 150;

  private final HistoryController controller;
  private final JTextField idField = new JTextField(16);
  private final JButton showButton = new JButton("View history");
  private final JTextField compareIdField = new JTextField(12);
  private final JButton compareButton = new JButton("Compare");
  private final JLabel compareStatusLabel = new JLabel(" ");
  private final BiConsumer<String, String> onCompare;
  private final JLabel titleLabel = new JLabel(" ");
  private final JLabel statusLabel = new JLabel(PLACEHOLDER);
  private final JLabel noticeLabel = new JLabel(" ");
  private final JTextArea profileArea = new JTextArea();
  private final JLabel latestLabel = new JLabel(" ");
  private final JLabel changeLabel = new JLabel(" ");
  private final DefaultTableModel historyModel = readOnlyModel();
  private final DefaultTableModel categoryModel = readOnlyModel();
  private final DefaultListModel<String> deficiencyModel = new DefaultListModel<>();
  private final DefaultListModel<String> changeModel = new DefaultListModel<>();
  private final JPanel content = new JPanel();
  private boolean loading;
  private String requestedRsn = "";
  private String displayedRsn = "";

  /**
   * Creates the history screen.
   */
  public HistoryView(HistoryController controller, HistoryViewModel viewModel) {
    this(controller, viewModel, (firstRsn, secondRsn) -> { });
  }

  /**
   * Creates the history screen with an action for comparing the displayed building to another.
   *
   * <p>The callback keeps this view independent of the Compare use case and its controller.
   */
  public HistoryView(
      HistoryController controller,
      HistoryViewModel viewModel,
      BiConsumer<String, String> onCompare) {
    this.controller = controller;
    this.onCompare = onCompare;

    setLayout(new BorderLayout(10, 10));
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildHeader(), BorderLayout.NORTH);
    add(buildContent(), BorderLayout.CENTER);
    content.setVisible(false);
    showButton.addActionListener(event -> showBuilding(idField.getText()));
    compareButton.setEnabled(false);
    compareButton.addActionListener(event -> requestComparison());
    idField.addActionListener(event -> showBuilding(idField.getText()));

    viewModel.addPropertyChangeListener(event -> {
      if (HistoryViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
        HistoryState state = (HistoryState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  private static JScrollPane tableScroll(DefaultTableModel model) {
    JTable table = new JTable(model);
    table.setFillsViewportHeight(true);
    table.setRowHeight(24);
    table.setDefaultEditor(Object.class, null);
    table.getTableHeader().setReorderingAllowed(false);
    return fixedHeight(new JScrollPane(table));
  }

  private static JScrollPane listScroll(DefaultListModel<String> model) {
    return fixedHeight(new JScrollPane(new JList<>(model)));
  }

  private static JScrollPane fixedHeight(JScrollPane scroll) {
    scroll.setPreferredSize(new Dimension(600, TABLE_HEIGHT));
    scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, TABLE_HEIGHT));
    return scroll;
  }

  private static DefaultTableModel readOnlyModel() {
    return new DefaultTableModel();
  }

  private static void fill(DefaultListModel<String> model, List<String> lines, String empty) {
    model.clear();
    if (lines.isEmpty()) {
      model.addElement(empty);
      return;
    }
    lines.forEach(model::addElement);
  }

  private static Object[][] toArray(List<List<String>> rows) {
    Object[][] data = new Object[rows.size()][];
    for (int i = 0; i < rows.size(); i++) {
      data[i] = rows.get(i).toArray();
    }
    return data;
  }

  /**
   * Loads and shows the evaluation history of the building with the given ID.
   */
  public void showBuilding(String rsn) {
    if (loading) {
      return;
    }
    loading = true;
    idField.setText(rsn.trim());
    requestedRsn = rsn.trim();
    compareButton.setEnabled(false);
    showButton.setEnabled(false);
    idField.setEnabled(false);
    statusLabel.setText("Loading building " + rsn.trim() + "...");
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(rsn);
        return null;
      }

      @Override
      protected void done() {
        loading = false;
        showButton.setEnabled(true);
        idField.setEnabled(true);
        try {
          get();
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException ex) {
          showError("The building history failed to load unexpectedly. Try again.");
        }
      }
    }.execute();
  }

  private void requestComparison() {
    String firstRsn = displayedRsn;
    String secondRsn = compareIdField.getText().trim();
    if (firstRsn.isBlank() || secondRsn.isBlank()) {
      compareStatusLabel.setText("Enter a second building ID to compare.");
      return;
    }
    if (firstRsn.equalsIgnoreCase(secondRsn)) {
      compareStatusLabel.setText("Choose two different buildings to compare.");
      return;
    }
    compareButton.setEnabled(false);
    compareStatusLabel.setText("Opening comparison...");
    onCompare.accept(firstRsn, secondRsn);
    compareButton.setEnabled(true);
  }

  private JPanel buildHeader() {
    JPanel header = new JPanel();
    header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
    JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    bar.add(new JLabel("Building ID:"));
    bar.add(idField);
    bar.add(showButton);
    bar.setAlignmentX(Component.LEFT_ALIGNMENT);
    header.add(bar);
    JPanel compareBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    compareBar.add(new JLabel("Compare with building ID:"));
    compareBar.add(compareIdField);
    compareBar.add(compareButton);
    compareBar.setAlignmentX(Component.LEFT_ALIGNMENT);
    header.add(compareBar);
    compareStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    header.add(compareStatusLabel);
    titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));
    noticeLabel.setForeground(new Color(150, 90, 0));
    for (JLabel label : List.of(titleLabel, statusLabel, noticeLabel)) {
      label.setAlignmentX(Component.LEFT_ALIGNMENT);
      header.add(label);
      header.add(Box.createVerticalStrut(4));
    }
    return header;
  }

  private JScrollPane buildContent() {
    content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
    profileArea.setEditable(false);
    profileArea.setOpaque(false);
    profileArea.setBorder(null);
    addSection(null, profileArea);
    addSection(null, latestLabel);
    addSection(null, changeLabel);
    addSection("Score history (oldest first)", tableScroll(historyModel));
    addSection("Deficiencies in the latest evaluation", listScroll(deficiencyModel));
    addSection("Changed since the previous evaluation", listScroll(changeModel));
    addSection("Results in the latest evaluation", tableScroll(categoryModel));
    JScrollPane scroll = new JScrollPane(content);
    scroll.setBorder(null);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    return scroll;
  }

  private void addSection(String heading, JComponent component) {
    if (heading != null) {
      JLabel label = new JLabel(heading);
      label.setFont(label.getFont().deriveFont(Font.BOLD));
      label.setAlignmentX(Component.LEFT_ALIGNMENT);
      label.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
      content.add(label);
    }
    component.setAlignmentX(Component.LEFT_ALIGNMENT);
    content.add(component);
  }

  private void showError(String message) {
    render(HistoryState.error(message));
  }

  private void render(HistoryState state) {
    if (!state.getErrorMessage().isEmpty()) {
      content.setVisible(false);
      compareButton.setEnabled(false);
      displayedRsn = "";
      titleLabel.setText(" ");
      noticeLabel.setText(" ");
      statusLabel.setText(state.getErrorMessage());
      return;
    }
    titleLabel.setText(state.getTitle());
    displayedRsn = requestedRsn;
    compareButton.setEnabled(true);
    compareStatusLabel.setText(" ");
    statusLabel.setText(" ");
    noticeLabel.setText(state.getNotice().isEmpty() ? " " : state.getNotice());
    profileArea.setText(String.join("\n", state.getProfileLines()));
    latestLabel.setText(state.getLatestSummary());
    changeLabel.setText(state.getChangeSummary().isEmpty() ? " " : state.getChangeSummary());
    historyModel.setDataVector(
        toArray(state.getHistoryRows()), HistoryViewModel.HISTORY_COLUMNS.toArray());
    fillCategories(state.getCategoryRows());
    fill(deficiencyModel, state.getDeficiencies(), "No deficiencies in the latest evaluation.");
    fill(changeModel, state.getChanges(), "No item scores changed.");
    content.setVisible(true);
    content.revalidate();
  }

  /**
   * Drops the category column when the data has no categories, so it is not one repeated value.
   */
  private void fillCategories(List<List<String>> rows) {
    Set<String> categories = new HashSet<>();
    for (List<String> row : rows) {
      categories.add(row.get(0));
    }
    boolean showCategory = categories.size() > 1;
    List<String> columns = HistoryViewModel.CATEGORY_COLUMNS;
    int first = showCategory ? 0 : 1;
    Object[][] data = new Object[rows.size()][];
    for (int i = 0; i < rows.size(); i++) {
      data[i] = rows.get(i).subList(first, columns.size()).toArray();
    }
    categoryModel.setDataVector(data, columns.subList(first, columns.size()).toArray());
  }
}
