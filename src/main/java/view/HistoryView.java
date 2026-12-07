package view;

import interface_adapter.view_history.HistoryController;
import interface_adapter.view_history.HistoryState;
import interface_adapter.view_history.HistoryViewModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Building history screen that presents evaluations as a vertical timeline.
 */
public final class HistoryView extends JPanel {
  private static final String PLACEHOLDER = " ";
  private static final Color ATTENTION = UiTheme.NAVY;
  private static final int RAIL_NODE_Y = 22;
  private static final int COLUMN_GAP = 12;
  private static final int PROFILE_WIDTH = 170;
  private static final int SUMMARY_WIDTH = 360;
  private static final int ISSUE_WIDTH = 180;

  private final HistoryController controller;
  private final JTextField idField = new JTextField(16);
  private final JButton showButton = UiTheme.primaryButton("View history");
  private final JTextField compareIdField = new JTextField(12);
  private final JButton compareButton = UiTheme.secondaryButton("Compare");
  private final JLabel compareStatusLabel = new JLabel(" ");
  private final BiConsumer<String, String> compareAction;
  private final JLabel titleLabel = new JLabel(" ");
  private final JLabel statusLabel = new JLabel(PLACEHOLDER);
  private final JLabel noticeLabel = new JLabel(" ");
  private final JProgressBar progressBar = UiTheme.progressBar();
  private final JPanel statusRow = UiTheme.statusPanel(statusLabel, progressBar);
  private final JPanel profileBody = new JPanel();
  private final JPanel timelineBody = new JPanel();
  private final ScrollablePanel content = new ScrollablePanel(new RatioLayout());
  private boolean loading;
  private String pendingId;
  private String activeId = "";
  private String displayedId = "";

  /**
   * Creates the building history screen.
   *
   * @param controller loads the history of a building
   * @param viewModel observable state of the history screen
   */
  public HistoryView(HistoryController controller, HistoryViewModel viewModel) {
    this(controller, viewModel, (firstRsn, secondRsn) -> {});
  }

  /**
   * Creates the history screen with an action for comparing this building to another.
   *
   * @param controller loads the history of a building
   * @param viewModel observable state of the history screen
   * @param compareAction opens a comparison for the two RSNs
   */
  public HistoryView(
          HistoryController controller,
          HistoryViewModel viewModel,
          BiConsumer<String, String> compareAction) {
    this.controller = controller;
    this.compareAction = compareAction == null ? (firstRsn, secondRsn) -> {} : compareAction;

    setLayout(new BorderLayout(0, 14));
    setBackground(UiTheme.BACKGROUND);
    setBorder(BorderFactory.createEmptyBorder(
            UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING,
            UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING));
    add(buildHeader(), BorderLayout.NORTH);
    add(buildContent(), BorderLayout.CENTER);
    content.setVisible(false);
    showButton.addActionListener(event -> showBuilding(idField.getText()));
    idField.addActionListener(event -> showBuilding(idField.getText()));
    compareButton.setEnabled(false);
    compareButton.addActionListener(event -> compareBuildings());
    compareIdField.addActionListener(event -> compareBuildings());

    viewModel.addPropertyChangeListener(event -> {
      if (HistoryViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
        HistoryState state = (HistoryState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  /**
   * Loads and shows the evaluation history of the building with the given ID.
   *
   * @param rsn RentSafeTO building ID
   */
  public void showBuilding(String rsn) {
    final String id = rsn == null ? "" : rsn.trim();
    idField.setText(id);
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText("Loading building " + id + "...");
    statusRow.setVisible(true);
    compareButton.setEnabled(false);
    displayedId = "";
    compareStatusLabel.setText(" ");
    if (loading) {
      pendingId = id;
      return;
    }
    if (id.isEmpty()) {
      content.setVisible(false);
      titleLabel.setText(" ");
      noticeLabel.setVisible(false);
      statusLabel.setForeground(ATTENTION);
      statusLabel.setText("Enter a building ID to view its history.");
      statusRow.setVisible(true);
      revalidate();
      return;
    }
    loading = true;
    activeId = id;
    showButton.setEnabled(false);
    idField.setEnabled(false);
    progressBar.setVisible(true);
    noticeLabel.setVisible(false);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(id);
        return null;
      }

      @Override
      protected void done() {
        loading = false;
        showButton.setEnabled(true);
        idField.setEnabled(true);
        progressBar.setVisible(false);
        try {
          get();
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException ex) {
          render(HistoryState.error(
                  "The building history failed to load unexpectedly. Try again."));
        }
        String next = pendingId;
        pendingId = null;
        if (next != null) {
          showBuilding(next);
        }
      }
    }.execute();
  }

  private void compareBuildings() {
    String secondRsn = compareIdField.getText() == null
            ? "" : compareIdField.getText().trim();
    if (displayedId.isBlank() || secondRsn.isBlank()) {
      compareStatusLabel.setText("Enter a second building ID to compare.");
      return;
    }
    if (displayedId.equalsIgnoreCase(secondRsn)) {
      compareStatusLabel.setText("Choose two different buildings to compare.");
      return;
    }
    compareButton.setEnabled(false);
    compareStatusLabel.setText("Opening comparison...");
    compareAction.accept(displayedId, secondRsn);
    compareButton.setEnabled(true);
  }

  private JComponent buildHeader() {
    JPanel header = new JPanel(new GridBagLayout());
    header.setOpaque(false);

    JPanel top = new JPanel();
    top.setOpaque(false);
    top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
    JPanel pageHeader = UiTheme.pageHeader(
            "Building history", "Scores, deficiencies, and changes over time.");
    pageHeader.setBorder(BorderFactory.createEmptyBorder());
    pageHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
    top.add(pageHeader);
    top.add(Box.createVerticalStrut(10));

    final JPanel bar = UiTheme.card(new FlowLayout(FlowLayout.LEFT, 10, 2));
    idField.setFont(UiTheme.font(Font.PLAIN, 14));
    idField.putClientProperty("JTextField.placeholderText", "Building ID");
    idField.putClientProperty("JTextField.showClearButton", true);
    idField.getAccessibleContext().setAccessibleName("Building ID");
    bar.add(idField);
    bar.add(showButton);
    compareIdField.setFont(UiTheme.font(Font.PLAIN, 14));
    compareIdField.putClientProperty("JTextField.placeholderText", "Second building ID");
    compareIdField.putClientProperty("JTextField.showClearButton", true);
    compareIdField.getAccessibleContext().setAccessibleName("Second building ID");
    bar.add(compareIdField);
    bar.add(compareButton);
    bar.setAlignmentX(Component.LEFT_ALIGNMENT);
    top.add(bar);

    titleLabel.setFont(UiTheme.font(Font.BOLD, 22));
    titleLabel.setForeground(UiTheme.TEXT);
    titleLabel.setHorizontalAlignment(SwingConstants.LEFT);
    JPanel titleRow = new JPanel(new BorderLayout());
    titleRow.setOpaque(false);
    titleRow.add(titleLabel, BorderLayout.WEST);

    noticeLabel.setFont(UiTheme.font(Font.PLAIN, 12));
    noticeLabel.setForeground(ATTENTION);
    noticeLabel.setVisible(false);

    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.weightx = 1;
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.anchor = GridBagConstraints.WEST;

    constraints.gridy = 0;
    constraints.insets = new Insets(0, 0, 14, 0);
    header.add(top, constraints);
    constraints.gridy = 1;
    constraints.insets = new Insets(0, 0, 4, 0);
    header.add(titleRow, constraints);
    constraints.gridy = 2;
    header.add(statusRow, constraints);
    constraints.gridy = 3;
    constraints.insets = new Insets(0, 0, 4, 0);
    header.add(noticeLabel, constraints);
    compareStatusLabel.setFont(UiTheme.font(Font.PLAIN, 12));
    compareStatusLabel.setForeground(ATTENTION);
    constraints.gridy = 4;
    constraints.insets = new Insets(0, 0, 0, 0);
    header.add(compareStatusLabel, constraints);
    statusRow.setVisible(false);
    return header;
  }

  private JScrollPane buildContent() {
    content.setOpaque(false);
    profileBody.setOpaque(false);
    profileBody.setLayout(new BoxLayout(profileBody, BoxLayout.Y_AXIS));
    timelineBody.setOpaque(false);
    timelineBody.setLayout(new BoxLayout(timelineBody, BoxLayout.Y_AXIS));
    timelineBody.setAlignmentX(Component.LEFT_ALIGNMENT);

    content.add(buildProfileCard());
    content.add(buildTimelineColumn());

    JScrollPane scroll = new JScrollPane(content);
    scroll.setBorder(null);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    return scroll;
  }

  private JPanel buildProfileCard() {
    JPanel card = UiTheme.card(new BorderLayout(0, 10));
    card.add(sectionHeading("Profile"), BorderLayout.NORTH);
    card.add(profileBody, BorderLayout.CENTER);
    return card;
  }

  private JPanel buildTimelineColumn() {
    JPanel column = new JPanel(new BorderLayout(0, 8));
    column.setOpaque(false);
    column.add(sectionHeading("Evaluation timeline"), BorderLayout.NORTH);
    column.add(timelineBody, BorderLayout.CENTER);
    return column;
  }

  private void render(HistoryState state) {
    progressBar.setVisible(false);
    if (!state.getErrorMessage().isEmpty()) {
      content.setVisible(false);
      displayedId = "";
      compareButton.setEnabled(false);
      titleLabel.setText(" ");
      noticeLabel.setText(" ");
      noticeLabel.setVisible(false);
      statusLabel.setForeground(ATTENTION);
      statusLabel.setText(state.getErrorMessage());
      statusRow.setVisible(true);
      revalidate();
      repaint();
      return;
    }
    statusLabel.setForeground(UiTheme.MUTED);
    statusLabel.setText(" ");
    statusRow.setVisible(false);
    displayedId = activeId;
    compareButton.setEnabled(!displayedId.isBlank());
    compareStatusLabel.setText(" ");
    titleLabel.setText(state.getTitle().isBlank() ? " " : state.getTitle());
    noticeLabel.setText(state.getNotice());
    noticeLabel.setVisible(!state.getNotice().isEmpty());
    renderProfile(state.getProfileLines());
    renderTimeline(state);
    content.setVisible(true);
    content.revalidate();
    revalidate();
    repaint();
  }

  private void renderProfile(List<String> lines) {
    profileBody.removeAll();
    if (lines.isEmpty()) {
      profileBody.add(wrappedLabel(
              "No profile details are available.", PROFILE_WIDTH, Font.PLAIN, 13, UiTheme.MUTED));
    } else {
      boolean first = true;
      for (String line : lines) {
        if (!first) {
          profileBody.add(Box.createVerticalStrut(9));
        }
        int separator = line.indexOf(':');
        String key = separator > 0 ? line.substring(0, separator) : line;
        String value = separator > 0 ? line.substring(separator + 1).trim() : "";
        profileBody.add(label(key, Font.BOLD, 11, UiTheme.MUTED));
        profileBody.add(Box.createVerticalStrut(2));
        profileBody.add(wrappedLabel(value, PROFILE_WIDTH, Font.PLAIN, 13, UiTheme.TEXT));
        first = false;
      }
    }
    profileBody.revalidate();
    profileBody.repaint();
  }

  private void renderTimeline(HistoryState state) {
    timelineBody.removeAll();
    List<List<String>> rows = state.getHistoryRows();
    if (rows.isEmpty()) {
      String message = state.getLatestSummary().isBlank()
              ? "No evaluations are on record for this building."
              : state.getLatestSummary();
      JPanel empty = UiTheme.card(new BorderLayout());
      empty.setAlignmentX(Component.LEFT_ALIGNMENT);
      empty.add(wrappedLabel(message, SUMMARY_WIDTH, Font.PLAIN, 13, UiTheme.MUTED),
              BorderLayout.CENTER);
      empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, empty.getPreferredSize().height));
      timelineBody.add(empty);
    } else {
      int newest = rows.size() - 1;
      timelineBody.add(timelineEntry(
              newestCard(state, rows.get(newest)), true, rows.size() == 1, UiTheme.ACCENT));
      for (int i = rows.size() - 2; i >= 0; i--) {
        timelineBody.add(timelineEntry(
                compactCard(rows.get(i)), false, i == 0, UiTheme.ACCENT));
      }
    }
    timelineBody.add(Box.createVerticalGlue());
    timelineBody.revalidate();
    timelineBody.repaint();
  }

  private static JPanel timelineEntry(
          JComponent card, boolean first, boolean last, Color nodeColor) {
    JPanel entry = new JPanel(new BorderLayout());
    entry.setOpaque(false);
    entry.setAlignmentX(Component.LEFT_ALIGNMENT);
    entry.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
    entry.add(new TimelineRail(first, last, nodeColor), BorderLayout.WEST);
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    entry.add(card, BorderLayout.CENTER);
    entry.setMaximumSize(new Dimension(Integer.MAX_VALUE, entry.getPreferredSize().height));
    return entry;
  }

  private static JPanel newestCard(HistoryState state, List<String> row) {
    JPanel card = UiTheme.card(new BorderLayout(0, 12));
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    card.add(newestHeader(row), BorderLayout.NORTH);

    JPanel body = new JPanel();
    body.setOpaque(false);
    body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
    JPanel summary = new JPanel(new BorderLayout(16, 0));
    summary.setOpaque(false);
    summary.add(scoreBlock(cell(row, 2)), BorderLayout.WEST);
    summary.add(metricsRow(row), BorderLayout.CENTER);
    body.add(summary);
    if (!state.getChangeSummary().isEmpty()) {
      body.add(Box.createVerticalStrut(10));
      body.add(changeSummary(state.getChangeSummary()));
    }
    body.add(Box.createVerticalStrut(12));
    body.add(issueRow(state));
    card.add(body, BorderLayout.CENTER);
    return card;
  }

  private static JPanel newestHeader(List<String> row) {
    JPanel header = new JPanel(new BorderLayout(10, 0));
    header.setOpaque(false);
    header.add(yearBadge(cell(row, 0)), BorderLayout.WEST);

    JPanel details = new JPanel();
    details.setOpaque(false);
    details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
    details.add(label("Latest evaluation", Font.BOLD, 12, UiTheme.NAVY));
    details.add(Box.createVerticalStrut(2));
    details.add(label(completedText(cell(row, 1)), Font.PLAIN, 12, UiTheme.MUTED));
    header.add(details, BorderLayout.CENTER);
    return header;
  }

  private static JPanel metricsRow(List<String> row) {
    JPanel metrics = new JPanel(new GridLayout(1, 3, 8, 0));
    metrics.setOpaque(false);
    metrics.add(statPanel("Proactive", cell(row, 3)));
    metrics.add(statPanel("Reactive", cell(row, 4)));
    metrics.add(statPanel("Deficiencies", cell(row, 5)));
    return metrics;
  }

  private static JPanel scoreBlock(String score) {
    String value = score;
    String suffix = "";
    int slash = score.indexOf('/');
    if (slash > 0) {
      value = score.substring(0, slash);
      suffix = score.substring(slash);
    }
    JPanel block = new JPanel();
    block.setOpaque(false);
    block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));

    JPanel scoreRow = new JPanel();
    scoreRow.setOpaque(false);
    scoreRow.setLayout(new BoxLayout(scoreRow, BoxLayout.X_AXIS));
    JLabel valueLabel = label(value, Font.BOLD, 38, UiTheme.ACCENT);
    JLabel suffixLabel = label(suffix, Font.PLAIN, 14, UiTheme.MUTED);
    valueLabel.setAlignmentY(Component.BOTTOM_ALIGNMENT);
    suffixLabel.setAlignmentY(Component.BOTTOM_ALIGNMENT);
    scoreRow.add(valueLabel);
    scoreRow.add(Box.createHorizontalStrut(3));
    scoreRow.add(suffixLabel);
    scoreRow.add(Box.createHorizontalGlue());

    block.add(scoreRow);
    block.add(Box.createVerticalStrut(2));
    block.add(label("Overall score", Font.PLAIN, 11, UiTheme.MUTED));
    return block;
  }

  private static JPanel issueRow(HistoryState state) {
    JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
    row.setOpaque(false);
    row.add(subCard(
            "Deficiencies",
            state.getDeficiencies(),
            "No deficiencies in the latest evaluation."));
    row.add(subCard(
            "Changes since previous",
            state.getChanges(),
            "No item scores changed."));
    return row;
  }

  private static JPanel subCard(String title, List<String> lines, String emptyText) {
    JPanel card = new JPanel();
    card.setOpaque(true);
    card.setBackground(UiTheme.ROW_ALT);
    card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)));
    card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
    card.add(label(title, Font.BOLD, 12, UiTheme.NAVY));
    card.add(Box.createVerticalStrut(6));
    if (lines.isEmpty()) {
      card.add(wrappedLabel(emptyText, ISSUE_WIDTH, Font.PLAIN, 12, UiTheme.MUTED));
    } else {
      boolean first = true;
      for (String line : lines) {
        if (!first) {
          card.add(Box.createVerticalStrut(4));
        }
        card.add(wrappedLabel(line, ISSUE_WIDTH, Font.PLAIN, 12, UiTheme.TEXT));
        first = false;
      }
    }
    return card;
  }

  private static JPanel compactCard(List<String> row) {
    JPanel card = UiTheme.card(new BorderLayout(12, 0));
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    card.add(yearBadge(cell(row, 0)), BorderLayout.WEST);

    JPanel details = new JPanel();
    details.setOpaque(false);
    details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
    details.add(label(completedText(cell(row, 1)), Font.PLAIN, 12, UiTheme.MUTED));
    details.add(Box.createVerticalStrut(3));
    details.add(label(
            "Proactive " + cell(row, 3) + "  -  Reactive " + cell(row, 4),
            Font.PLAIN, 12, UiTheme.TEXT));
    details.add(Box.createVerticalStrut(2));
    details.add(label("Deficiencies " + cell(row, 5), Font.PLAIN, 12, UiTheme.MUTED));
    card.add(details, BorderLayout.CENTER);

    JPanel score = new JPanel();
    score.setOpaque(false);
    score.setLayout(new BoxLayout(score, BoxLayout.Y_AXIS));
    score.add(label(cell(row, 2), Font.BOLD, 20, UiTheme.ACCENT));
    score.add(Box.createVerticalStrut(1));
    score.add(label("Score", Font.PLAIN, 11, UiTheme.MUTED));
    card.add(score, BorderLayout.EAST);
    return card;
  }

  private static JPanel statPanel(String caption, String value) {
    JPanel panel = new JPanel();
    panel.setOpaque(true);
    panel.setBackground(UiTheme.ROW_ALT);
    panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    panel.add(label(caption, Font.PLAIN, 11, UiTheme.MUTED));
    panel.add(Box.createVerticalStrut(2));
    panel.add(label(value, Font.BOLD, 16, UiTheme.TEXT));
    return panel;
  }

  private static JLabel yearBadge(String year) {
    JLabel badge = new JLabel(year, SwingConstants.CENTER);
    badge.setOpaque(true);
    badge.setBackground(UiTheme.NAVY);
    badge.setForeground(Color.WHITE);
    badge.setFont(UiTheme.font(Font.BOLD, 12));
    badge.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
    return badge;
  }

  private static JLabel sectionHeading(String text) {
    JLabel label = new JLabel(text);
    label.setFont(UiTheme.font(Font.BOLD, 14));
    label.setForeground(UiTheme.NAVY);
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 2));
    return label;
  }

  private static JLabel label(String text, int style, int size, Color color) {
    JLabel label = new JLabel(text);
    label.setFont(UiTheme.font(style, size));
    label.setForeground(color);
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    Dimension preferred = label.getPreferredSize();
    Dimension padded = new Dimension(preferred.width + 6, preferred.height);
    label.setPreferredSize(padded);
    label.setMaximumSize(padded);
    return label;
  }

  private static JPanel changeSummary(String summary) {
    JPanel panel = new JPanel();
    panel.setOpaque(false);
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    int split = summary.indexOf(" (");
    if (split > 0) {
      panel.add(wrappedLabel(
              summary.substring(0, split), SUMMARY_WIDTH, Font.PLAIN, 13, UiTheme.MUTED));
      panel.add(wrappedLabel(
              summary.substring(split + 1), SUMMARY_WIDTH, Font.PLAIN, 13, UiTheme.MUTED));
    } else {
      panel.add(wrappedLabel(
              summary, SUMMARY_WIDTH, Font.PLAIN, 13, UiTheme.MUTED));
    }
    return panel;
  }

  private static JLabel wrappedLabel(
          String text, int width, int style, int size, Color color) {
    JLabel label = new JLabel(
            "<html><div style='width:" + width + "px'>" + escapeHtml(text) + "</div></html>");
    label.setFont(UiTheme.font(style, size));
    label.setForeground(color);
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    label.setBorder(BorderFactory.createEmptyBorder(0, 1, 0, 3));
    return label;
  }

  private static String escapeHtml(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  private static String completedText(String value) {
    if (value.isBlank() || "Not recorded".equalsIgnoreCase(value) || "N/A".equals(value)) {
      return "Completed date not recorded";
    }
    return "Completed " + value;
  }

  private static String cell(List<String> row, int index) {
    return index < row.size() ? DisplayFormat.text(row.get(index)) : "N/A";
  }

  private static final class RatioLayout implements LayoutManager {
    private final double leftRatio;

    private RatioLayout() {
      leftRatio = 0.3;
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
    }

    @Override
    public void removeLayoutComponent(Component component) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
      if (parent.getComponentCount() < 2) {
        return new Dimension(0, 0);
      }
      Dimension left = parent.getComponent(0).getPreferredSize();
      Dimension right = parent.getComponent(1).getPreferredSize();
      return new Dimension(
              left.width + COLUMN_GAP + right.width,
              Math.max(left.height, right.height));
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
      if (parent.getComponentCount() < 2) {
        return new Dimension(0, 0);
      }
      Dimension left = parent.getComponent(0).getMinimumSize();
      Dimension right = parent.getComponent(1).getMinimumSize();
      return new Dimension(
              left.width + COLUMN_GAP + right.width,
              Math.max(left.height, right.height));
    }

    @Override
    public void layoutContainer(Container parent) {
      if (parent.getComponentCount() < 2) {
        return;
      }
      Insets insets = parent.getInsets();
      int width = parent.getWidth() - insets.left - insets.right;
      int height = parent.getHeight() - insets.top - insets.bottom;
      int leftWidth = Math.max(0, (int) Math.round((width - COLUMN_GAP) * leftRatio));
      Component left = parent.getComponent(0);
      Component right = parent.getComponent(1);
      left.setBounds(insets.left, insets.top, leftWidth, left.getPreferredSize().height);
      right.setBounds(
              insets.left + leftWidth + COLUMN_GAP,
              insets.top,
              Math.max(0, width - leftWidth - COLUMN_GAP),
              height);
    }
  }

  private static final class TimelineRail extends JPanel {
    private final boolean first;
    private final boolean last;
    private final Color nodeColor;

    private TimelineRail(boolean first, boolean last, Color nodeColor) {
      this.first = first;
      this.last = last;
      this.nodeColor = nodeColor;
      setOpaque(false);
      setPreferredSize(new Dimension(24, 1));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      Graphics2D g2 = (Graphics2D) graphics.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      int x = getWidth() / 2;
      int top = first ? RAIL_NODE_Y : 0;
      int bottom = last ? RAIL_NODE_Y : getHeight();
      g2.setColor(UiTheme.BORDER);
      g2.setStroke(new BasicStroke(1f));
      g2.drawLine(x, top, x, bottom);
      int node = 9;
      g2.setColor(nodeColor);
      g2.fillRect(x - node / 2, RAIL_NODE_Y - node / 2, node, node);
      g2.dispose();
    }
  }

  private static final class ScrollablePanel extends JPanel implements Scrollable {
    private ScrollablePanel(LayoutManager layout) {
      super(layout);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(
            Rectangle visibleRect, int orientation, int direction) {
      return 16;
    }

    @Override
    public int getScrollableBlockIncrement(
            Rectangle visibleRect, int orientation, int direction) {
      return Math.max(visibleRect.height - 20, 20);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }
}
