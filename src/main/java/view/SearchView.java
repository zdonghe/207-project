package view;

import interface_adapter.save_favourite.SaveFavouriteController;
import interface_adapter.save_favourite.SaveFavouriteState;
import interface_adapter.save_favourite.SaveFavouriteViewModel;
import interface_adapter.search.SearchController;
import interface_adapter.search.SearchRow;
import interface_adapter.search.SearchState;
import interface_adapter.search.SearchViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Search screen with a results list on the left and a building preview on the right.
 */
public final class SearchView extends JPanel implements Screen {
  private static final String EMPTY_PREVIEW = "empty";
  private static final String DETAILS_PREVIEW = "details";
  private static final int ROW_HEIGHT = 58;
  private static final int SPLIT_GAP = 12;
  private static final double RESULTS_SHARE = 0.55;

  private final SearchController controller;
  private final SearchViewModel viewModel;
  private final SaveFavouriteController saveController;
  private final Consumer<String> openHistory;
  private final JTextField queryField = new JTextField(26);
  private final JButton searchButton = UiTheme.primaryButton("Search");
  private final JLabel statusLabel = new JLabel("Ready to search.");
  private final JProgressBar progressBar = UiTheme.progressBar();
  private final DefaultListModel<SearchRow> resultModel = new DefaultListModel<>();
  private final JList<SearchRow> resultsList = new JList<>(resultModel);
  private final JLabel resultsCountLabel = new JLabel("0 results");
  private final CardLayout previewLayout = new CardLayout();
  private final JPanel previewCards = new JPanel(previewLayout);
  private final JLabel previewAddress = new JLabel(" ");
  private final JLabel previewScore = new JLabel(" ");
  private final JLabel previewYear = new JLabel(" ");
  private final JLabel previewWard = new JLabel(" ");
  private final JLabel previewRsn = new JLabel(" ");
  private final JButton historyButton = UiTheme.primaryButton("View full history");
  private final JButton copyButton = UiTheme.secondaryButton("Copy building ID");
  private final JButton saveButton = UiTheme.secondaryButton("Save favourite");
  private boolean searching;

  /**
   * Creates the search screen.
   *
   * @param controller runs building searches
   * @param viewModel publishes search results
   * @param saveController saves the selected building
   * @param saveViewModel publishes save feedback
   * @param openHistory opens the history screen for a building ID
   */
  public SearchView(
      SearchController controller,
      SearchViewModel viewModel,
      SaveFavouriteController saveController,
      SaveFavouriteViewModel saveViewModel,
      Consumer<String> openHistory) {
    this.controller = controller;
    this.viewModel = viewModel;
    this.saveController = saveController;
    this.openHistory = openHistory;

    queryField.setFont(UiTheme.font(Font.PLAIN, 14));
    queryField.putClientProperty("JTextField.placeholderText", "Address, ward, or building ID");
    queryField.putClientProperty("JTextField.showClearButton", true);
    queryField.getAccessibleContext().setAccessibleName("Building search");

    historyButton.setEnabled(false);
    copyButton.setEnabled(false);
    saveButton.setEnabled(false);
    historyButton.addActionListener(event -> openSelectedHistory());
    copyButton.setToolTipText("Copy the selected building ID to the clipboard.");
    copyButton.addActionListener(event -> copySelectedId());
    saveButton.addActionListener(event -> saveSelectedFavourite());
    saveViewModel.addPropertyChangeListener(event -> {
      if ("state".equals(event.getPropertyName())) {
        SaveFavouriteState state = (SaveFavouriteState) event.getNewValue();
        SwingUtilities.invokeLater(() -> showSaveFeedback(state));
      }
    });

    setLayout(new BorderLayout(0, 14));
    setBackground(UiTheme.BACKGROUND);
    setBorder(BorderFactory.createEmptyBorder(
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING,
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING));
    add(UiTheme.pageHeader(
        "Search buildings",
        "Find a rental building in Toronto."), BorderLayout.NORTH);

    JPanel content = new JPanel(new BorderLayout(0, 12));
    content.setOpaque(false);
    content.add(buildQueryBar(), BorderLayout.NORTH);
    content.add(buildSplitBody(), BorderLayout.CENTER);
    content.add(buildStatusBar(), BorderLayout.SOUTH);
    add(content, BorderLayout.CENTER);

    searchButton.addActionListener(event -> runSearch());
    queryField.addActionListener(event -> runSearch());
    viewModel.addPropertyChangeListener(event -> {
      if ("state".equals(event.getPropertyName())) {
        SearchState state = (SearchState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  /**
   * Fills the query field and runs a search.
   *
   * @param query address, ward, or building ID
   */
  public void search(String query) {
    if (query == null || query.isBlank()) {
      return;
    }
    queryField.setText(query.trim());
    runSearch();
  }

  /** Focuses the query field when the screen is shown. */
  @Override
  public void onShown() {
    SwingUtilities.invokeLater(queryField::requestFocusInWindow);
  }

  private JPanel buildQueryBar() {
    JPanel bar = UiTheme.card(new BorderLayout(10, 0));
    bar.add(queryField, BorderLayout.CENTER);
    bar.add(searchButton, BorderLayout.EAST);
    return bar;
  }

  private JPanel buildSplitBody() {
    JPanel split = new JPanel(new SplitLayout());
    split.setOpaque(false);
    split.add(buildResultsCard());
    split.add(buildPreviewCard());
    return split;
  }

  private JPanel buildResultsCard() {
    JPanel card = UiTheme.card(new BorderLayout(0, 10));
    card.add(buildResultsHeader(), BorderLayout.NORTH);
    card.add(buildResultsScroll(), BorderLayout.CENTER);
    return card;
  }

  private JPanel buildResultsHeader() {
    JPanel header = new JPanel(new BorderLayout(12, 0));
    header.setOpaque(false);

    JLabel title = new JLabel("Results");
    title.setFont(UiTheme.font(Font.BOLD, 14));
    title.setForeground(UiTheme.NAVY);
    resultsCountLabel.setFont(UiTheme.font(Font.PLAIN, 12));
    resultsCountLabel.setForeground(UiTheme.MUTED);
    resultsCountLabel.setHorizontalAlignment(SwingConstants.RIGHT);

    header.add(title, BorderLayout.WEST);
    header.add(resultsCountLabel, BorderLayout.EAST);
    return header;
  }

  private JScrollPane buildResultsScroll() {
    resultsList.setFont(UiTheme.font(Font.PLAIN, 13));
    resultsList.setBackground(UiTheme.CARD);
    resultsList.setSelectionBackground(UiTheme.SELECTION);
    resultsList.setSelectionForeground(UiTheme.TEXT);
    resultsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    resultsList.setFixedCellHeight(ROW_HEIGHT);
    resultsList.setBorder(BorderFactory.createEmptyBorder());
    resultsList.setCellRenderer(new ResultRenderer());
    resultsList.getAccessibleContext().setAccessibleName("Search results");
    resultsList.addListSelectionListener(event -> {
      if (!event.getValueIsAdjusting()) {
        updateSelection();
      }
    });
    JPopupMenu copyMenu = new JPopupMenu();
    JMenuItem copyItem = new JMenuItem("Copy building ID");
    copyItem.addActionListener(event -> copySelectedId());
    copyMenu.add(copyItem);
    resultsList.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        if (event.getClickCount() == 2) {
          SearchRow row = resultsList.getSelectedValue();
          if (row != null) {
            openHistory.accept(row.getRsn());
          }
        }
      }

      @Override
      public void mousePressed(MouseEvent event) {
        showCopyMenu(event);
      }

      @Override
      public void mouseReleased(MouseEvent event) {
        showCopyMenu(event);
      }

      private void showCopyMenu(MouseEvent event) {
        if (!event.isPopupTrigger()) {
          return;
        }
        int index = resultsList.locationToIndex(event.getPoint());
        if (index >= 0) {
          resultsList.setSelectedIndex(index);
        }
        copyItem.setEnabled(resultsList.getSelectedValue() != null);
        copyMenu.show(resultsList, event.getX(), event.getY());
      }
    });
    resultsList.getInputMap().put(KeyStroke.getKeyStroke("ctrl C"), "copyBuildingId");
    resultsList.getActionMap().put("copyBuildingId", new AbstractAction() {
      @Override
      public void actionPerformed(ActionEvent event) {
        copySelectedId();
      }
    });

    JScrollPane scroll = new JScrollPane(resultsList);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.getViewport().setBackground(UiTheme.CARD);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    return scroll;
  }

  private JPanel buildPreviewCard() {
    final JPanel card = UiTheme.card(new BorderLayout());
    previewCards.setOpaque(false);
    previewCards.add(buildEmptyPreview(), EMPTY_PREVIEW);
    previewCards.add(buildDetailsPreview(), DETAILS_PREVIEW);
    card.add(previewCards, BorderLayout.CENTER);
    return card;
  }

  private JPanel buildEmptyPreview() {
    JPanel panel = new JPanel(new GridBagLayout());
    panel.setOpaque(false);

    JPanel column = new JPanel();
    column.setOpaque(false);
    column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

    JLabel title = new JLabel("No building selected");
    title.setFont(UiTheme.font(Font.BOLD, 16));
    title.setForeground(UiTheme.MUTED);
    title.setAlignmentX(Component.CENTER_ALIGNMENT);
    JLabel hint = new JLabel("Choose a result or use the arrow keys.");
    hint.setFont(UiTheme.font(Font.PLAIN, 12));
    hint.setForeground(UiTheme.MUTED);
    hint.setAlignmentX(Component.CENTER_ALIGNMENT);

    column.add(title);
    column.add(Box.createVerticalStrut(6));
    column.add(hint);
    panel.add(column);
    return panel;
  }

  private JPanel buildDetailsPreview() {
    JPanel panel = new JPanel(new BorderLayout(0, 16));
    panel.setOpaque(false);

    JPanel content = new JPanel();
    content.setOpaque(false);
    content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

    JLabel eyebrow = new JLabel("SELECTED BUILDING");
    eyebrow.setFont(UiTheme.font(Font.BOLD, 11));
    eyebrow.setForeground(UiTheme.MUTED);
    eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

    previewAddress.setFont(UiTheme.font(Font.BOLD, 19));
    previewAddress.setForeground(UiTheme.TEXT);
    previewAddress.setAlignmentX(Component.LEFT_ALIGNMENT);

    JLabel scoreCaption = new JLabel("Latest score");
    scoreCaption.setFont(UiTheme.font(Font.PLAIN, 12));
    scoreCaption.setForeground(UiTheme.MUTED);
    scoreCaption.setAlignmentX(Component.LEFT_ALIGNMENT);
    previewScore.setFont(UiTheme.font(Font.BOLD, 40));
    previewScore.setForeground(UiTheme.ACCENT);
    previewScore.setAlignmentX(Component.LEFT_ALIGNMENT);

    JPanel facts = new JPanel();
    facts.setOpaque(false);
    facts.setLayout(new BoxLayout(facts, BoxLayout.Y_AXIS));
    facts.setAlignmentX(Component.LEFT_ALIGNMENT);
    facts.add(detailRow("Evaluation year", previewYear));
    facts.add(detailRow("Ward", previewWard));
    facts.add(detailRow("Building ID", previewRsn));

    content.add(eyebrow);
    content.add(Box.createVerticalStrut(6));
    content.add(previewAddress);
    content.add(Box.createVerticalStrut(18));
    content.add(scoreCaption);
    content.add(Box.createVerticalStrut(2));
    content.add(previewScore);
    content.add(Box.createVerticalStrut(18));
    content.add(facts);
    content.add(Box.createVerticalGlue());
    panel.add(content, BorderLayout.CENTER);

    JPanel actions = new JPanel(new GridLayout(3, 1, 0, 8));
    actions.setOpaque(false);
    actions.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
    actions.add(historyButton);
    actions.add(copyButton);
    actions.add(saveButton);
    panel.add(actions, BorderLayout.SOUTH);
    return panel;
  }

  private static JPanel detailRow(String caption, JLabel value) {
    JPanel row = new JPanel(new BorderLayout(12, 0));
    row.setOpaque(false);
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    row.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
        BorderFactory.createEmptyBorder(7, 0, 7, 0)));

    JLabel key = new JLabel(caption);
    key.setFont(UiTheme.font(Font.PLAIN, 12));
    key.setForeground(UiTheme.MUTED);
    value.setFont(UiTheme.font(Font.PLAIN, 13));
    value.setForeground(UiTheme.TEXT);
    value.setHorizontalAlignment(SwingConstants.RIGHT);

    row.add(key, BorderLayout.WEST);
    row.add(value, BorderLayout.EAST);
    return row;
  }

  private JPanel buildStatusBar() {
    JPanel bar = new JPanel(new BorderLayout());
    bar.setOpaque(false);
    bar.add(UiTheme.statusPanel(statusLabel, progressBar), BorderLayout.CENTER);
    return bar;
  }

  private void runSearch() {
    if (searching) {
      return;
    }
    final String query = queryField.getText();
    historyButton.setEnabled(false);
    copyButton.setEnabled(false);
    saveButton.setEnabled(false);
    searching = true;
    searchButton.setEnabled(false);
    queryField.setEnabled(false);
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText("Searching...");
    progressBar.setVisible(true);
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
        progressBar.setVisible(false);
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
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText(state.getMessage());
    resultModel.clear();
    for (SearchRow row : state.getRows()) {
      resultModel.addElement(row);
    }
    int count = resultModel.getSize();
    resultsCountLabel.setText(count + (count == 1 ? " result" : " results"));
    resultsList.clearSelection();
    if (count > 0) {
      resultsList.setSelectedIndex(0);
      SwingUtilities.invokeLater(resultsList::requestFocusInWindow);
    } else {
      SwingUtilities.invokeLater(queryField::requestFocusInWindow);
    }
    updateSelection();
  }

  private void updateSelection() {
    SearchRow row = resultsList.getSelectedValue();
    boolean selected = row != null;
    historyButton.setEnabled(selected);
    copyButton.setEnabled(selected);
    saveButton.setEnabled(selected);
    if (!selected) {
      previewLayout.show(previewCards, EMPTY_PREVIEW);
      return;
    }

    previewAddress.setText(addressOf(row));
    previewScore.setText(DisplayFormat.score(row.getLatestScore()));
    previewYear.setText(DisplayFormat.text(row.getEvaluationYear()));
    previewWard.setText(wardLabel(row));
    previewRsn.setText(DisplayFormat.text(row.getRsn()));
    previewLayout.show(previewCards, DETAILS_PREVIEW);
    previewCards.revalidate();
    previewCards.repaint();
  }

  private void openSelectedHistory() {
    SearchRow row = resultsList.getSelectedValue();
    if (row == null) {
      statusLabel.setText("Please select a building first.");
      return;
    }
    openHistory.accept(row.getRsn());
  }

  private void copySelectedId() {
    SearchRow row = resultsList.getSelectedValue();
    if (row == null) {
      statusLabel.setText("Please select a building first.");
      return;
    }
    String rsn = row.getRsn();
    if (rsn == null || rsn.isBlank()) {
      statusLabel.setText("No building ID is available.");
      return;
    }
    Toolkit.getDefaultToolkit().getSystemClipboard()
        .setContents(new StringSelection(rsn), null);
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText("Copied building ID " + rsn + ".");
  }

  private void saveSelectedFavourite() {
    SearchRow row = resultsList.getSelectedValue();
    if (row == null) {
      statusLabel.setText("Please select a building first.");
      return;
    }
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText("Saving favourite...");
    saveController.execute(row.getRsn());
  }

  private void showSaveFeedback(SaveFavouriteState state) {
    String message = state.getMessage();
    if (message == null || message.isBlank()) {
      message = state.isSuccess() ? "Saved to favourites." : "Could not save favourite.";
    }
    statusLabel.setText(message);
    statusLabel.setForeground(state.isSuccess() ? UiTheme.NAVY : UiTheme.MUTED);
  }

  private static String addressOf(SearchRow row) {
    if (row.getAddress().isBlank()) {
      return DisplayFormat.text(row.getDisplayName());
    }
    return row.getAddress();
  }

  private static String wardLabel(SearchRow row) {
    if (row.getWardName().isBlank()) {
      return DisplayFormat.text(row.getWard());
    }
    return DisplayFormat.text(row.getWard()) + " - " + row.getWardName();
  }

  private static String metaText(SearchRow row) {
    return wardLabel(row) + "  |  ID " + DisplayFormat.text(row.getRsn());
  }

  private static final class SplitLayout implements LayoutManager {
    @Override
    public void addLayoutComponent(String name, Component component) {
      // Children are positioned by index.
    }

    @Override
    public void removeLayoutComponent(Component component) {
      // Children are positioned by index.
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
      return layoutSize(parent, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
      return layoutSize(parent, false);
    }

    @Override
    public void layoutContainer(Container parent) {
      final Insets insets = parent.getInsets();
      final Component[] children = parent.getComponents();
      if (children.length == 0) {
        return;
      }
      final int width = parent.getWidth() - insets.left - insets.right;
      final int height = parent.getHeight() - insets.top - insets.bottom;
      final int available = Math.max(0, width - SPLIT_GAP);
      final int leftWidth = (int) Math.round(available * RESULTS_SHARE);
      children[0].setBounds(insets.left, insets.top, leftWidth, height);
      if (children.length > 1) {
        final int rightWidth = available - leftWidth;
        children[1].setBounds(
            insets.left + leftWidth + SPLIT_GAP, insets.top, rightWidth, height);
      }
    }

    private static Dimension layoutSize(Container parent, boolean preferred) {
      final Insets insets = parent.getInsets();
      int width = SPLIT_GAP;
      int height = 0;
      for (Component component : parent.getComponents()) {
        Dimension size = preferred
            ? component.getPreferredSize()
            : component.getMinimumSize();
        width += size.width;
        height = Math.max(height, size.height);
      }
      return new Dimension(
          width + insets.left + insets.right,
          height + insets.top + insets.bottom);
    }
  }

  private static final class ResultRenderer extends JPanel
      implements ListCellRenderer<SearchRow> {
    private final JLabel addressLabel = new JLabel();
    private final JLabel metaLabel = new JLabel();
    private final JLabel scoreLabel = new JLabel();

    private ResultRenderer() {
      super(new BorderLayout(12, 0));
      setOpaque(true);
      setBorder(BorderFactory.createCompoundBorder(
          BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
          BorderFactory.createEmptyBorder(8, 12, 8, 12)));

      addressLabel.setFont(UiTheme.font(Font.BOLD, 14));
      addressLabel.setForeground(UiTheme.TEXT);
      metaLabel.setFont(UiTheme.font(Font.PLAIN, 12));
      metaLabel.setForeground(UiTheme.MUTED);
      scoreLabel.setFont(UiTheme.font(Font.BOLD, 15));
      scoreLabel.setForeground(UiTheme.NAVY);
      scoreLabel.setHorizontalAlignment(SwingConstants.RIGHT);
      scoreLabel.setPreferredSize(new Dimension(74, 24));

      JPanel text = new JPanel();
      text.setOpaque(false);
      text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
      text.add(addressLabel);
      text.add(Box.createVerticalStrut(3));
      text.add(metaLabel);

      add(text, BorderLayout.CENTER);
      add(scoreLabel, BorderLayout.EAST);
    }

    @Override
    public Component getListCellRendererComponent(
        JList<? extends SearchRow> list,
        SearchRow value,
        int index,
        boolean isSelected,
        boolean cellHasFocus) {
      addressLabel.setText(addressOf(value));
      metaLabel.setText(metaText(value));
      scoreLabel.setText(DisplayFormat.score(value.getLatestScore()));
      setBackground(isSelected
          ? UiTheme.SELECTION
          : (index % 2 == 0 ? UiTheme.CARD : UiTheme.ROW_ALT));
      return this;
    }
  }
}
