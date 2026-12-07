package view;

import interface_adapter.compare.CompareController;
import interface_adapter.compare.CompareState;
import interface_adapter.compare.CompareViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import use_case.compare.CompareBuildingData;
import use_case.compare.CompareOutputData;
import use_case.compare.EvaluationComparisonRow;
import use_case.compare.WardBenchmarkData;

/** Displays the comparison of two buildings without owning comparison business rules. */
public final class CompareView extends JPanel implements Screen {
  private final CompareController controller;
  private final JLabel statusLabel =
      new JLabel("Enter two building IDs or open Compare from Building history.");
  private final JLabel titleLabel = new JLabel("Building comparison");
  private final JTextField firstIdField = new JTextField(10);
  private final JTextField secondIdField = new JTextField(10);
  private final JButton compareButton = UiTheme.primaryButton("Compare");
  private final JLabel summaryLabel = new JLabel(" ");
  private final JLabel firstBuildingLabel = new JLabel(" ");
  private final JLabel secondBuildingLabel = new JLabel(" ");
  private final JLabel firstBenchmarkLabel = new JLabel(" ");
  private final JLabel secondBenchmarkLabel = new JLabel(" ");
  private final DefaultTableModel tableModel = new DefaultTableModel(
          new Object[] {"Metric", "Building 1", "Building 2"}, 0) {
    @Override
    public boolean isCellEditable(int row, int column) {
      return false;
    }
  };
  private final ScoreChart chart = new ScoreChart();
  private boolean loading;

  /** Creates the comparison screen and subscribes it to comparison state updates. */
  public CompareView(CompareController controller, CompareViewModel viewModel) {
    this.controller = controller;
    setLayout(new BorderLayout(0, 14));
    setBackground(UiTheme.BACKGROUND);
    setBorder(BorderFactory.createEmptyBorder(
            UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING,
            UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING));

    titleLabel.setFont(UiTheme.font(Font.BOLD, 24));
    titleLabel.setForeground(UiTheme.TEXT);
    statusLabel.setFont(UiTheme.font(Font.PLAIN, 13));
    statusLabel.setForeground(UiTheme.MUTED);
    JPanel headerTop = new JPanel();
    headerTop.setOpaque(false);
    headerTop.setLayout(new BoxLayout(headerTop, BoxLayout.Y_AXIS));
    titleLabel.setAlignmentX(LEFT_ALIGNMENT);
    headerTop.add(titleLabel);
    headerTop.add(Box.createVerticalStrut(8));
    headerTop.add(buildControls());

    JPanel header = new JPanel(new BorderLayout(0, 6));
    header.setOpaque(false);
    header.add(headerTop, BorderLayout.NORTH);
    header.add(statusLabel, BorderLayout.CENTER);
    add(header, BorderLayout.NORTH);

    JTable table = new JTable(tableModel);
    UiTheme.styleTable(table);
    table.setFillsViewportHeight(true);
    UiTheme.sizeColumns(table, 200, 180, 180);
    JScrollPane tableScroll = new JScrollPane(table);
    tableScroll.setPreferredSize(new Dimension(600, 210));
    tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));

    JPanel detailLines = new JPanel();
    detailLines.setOpaque(false);
    detailLines.setLayout(new BoxLayout(detailLines, BoxLayout.Y_AXIS));
    for (JLabel label : List.of(firstBuildingLabel, secondBuildingLabel,
            firstBenchmarkLabel, secondBenchmarkLabel, summaryLabel)) {
      label.setAlignmentX(LEFT_ALIGNMENT);
      label.setFont(UiTheme.font(Font.PLAIN, 13));
      label.setForeground(UiTheme.TEXT);
      label.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
      detailLines.add(label);
    }
    summaryLabel.setFont(UiTheme.font(Font.BOLD, 14));
    JPanel details = UiTheme.card(new BorderLayout());
    details.add(detailLines, BorderLayout.CENTER);

    JPanel body = new JPanel();
    body.setOpaque(false);
    body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
    body.add(tableScroll);
    body.add(Box.createVerticalStrut(12));
    body.add(chart);
    body.add(Box.createVerticalStrut(12));
    body.add(details);
    JScrollPane bodyScroll = new JScrollPane(body);
    bodyScroll.setBorder(null);
    bodyScroll.setOpaque(false);
    bodyScroll.getViewport().setOpaque(false);
    bodyScroll.getVerticalScrollBar().setUnitIncrement(16);
    add(bodyScroll, BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(event -> {
      if (CompareViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
        CompareState state = (CompareState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  private JPanel buildControls() {
    JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    controls.setOpaque(false);

    JLabel firstLabel = new JLabel("Building 1 ID:");
    JLabel secondLabel = new JLabel("Building 2 ID:");
    for (JLabel label : List.of(firstLabel, secondLabel)) {
      label.setFont(UiTheme.font(Font.PLAIN, 13));
      label.setForeground(UiTheme.MUTED);
    }
    for (JTextField field : List.of(firstIdField, secondIdField)) {
      field.setFont(UiTheme.font(Font.PLAIN, 14));
      field.putClientProperty("JTextField.showClearButton", true);
      field.addActionListener(event -> compareFromFields());
    }
    firstIdField.putClientProperty("JTextField.placeholderText", "e.g. 4244920");
    secondIdField.putClientProperty("JTextField.placeholderText", "e.g. 4153763");
    firstIdField.getAccessibleContext().setAccessibleName("First building ID");
    secondIdField.getAccessibleContext().setAccessibleName("Second building ID");

    compareButton.addActionListener(event -> compareFromFields());
    controls.add(firstLabel);
    controls.add(firstIdField);
    controls.add(secondLabel);
    controls.add(secondIdField);
    controls.add(compareButton);
    return controls;
  }

  private void compareFromFields() {
    String first = firstIdField.getText() == null ? "" : firstIdField.getText().trim();
    String second = secondIdField.getText() == null ? "" : secondIdField.getText().trim();
    if (first.isBlank() || second.isBlank()) {
      statusLabel.setText("Enter two building IDs to compare.");
      return;
    }
    if (first.equalsIgnoreCase(second)) {
      statusLabel.setText("Choose two different buildings to compare.");
      return;
    }
    compare(first, second);
  }

  /** Starts a comparison in the background so the Swing event thread remains responsive. */
  public void compare(String firstRsn, String secondRsn) {
    String first = firstRsn == null ? "" : firstRsn.trim();
    String second = secondRsn == null ? "" : secondRsn.trim();
    firstIdField.setText(first);
    secondIdField.setText(second);
    if (loading) {
      statusLabel.setText("A comparison is already running.");
      return;
    }
    loading = true;
    compareButton.setEnabled(false);
    firstIdField.setEnabled(false);
    secondIdField.setEnabled(false);
    statusLabel.setText("Comparing buildings " + first + " and " + second + "...");
    tableModel.setRowCount(0);
    chart.setRows(List.of());
    summaryLabel.setText(" ");
    firstBuildingLabel.setText(" ");
    secondBuildingLabel.setText(" ");
    firstBenchmarkLabel.setText(" ");
    secondBenchmarkLabel.setText(" ");
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.compare(first, second);
        return null;
      }

      @Override
      protected void done() {
        loading = false;
        compareButton.setEnabled(true);
        firstIdField.setEnabled(true);
        secondIdField.setEnabled(true);
        try {
          get();
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
          statusLabel.setText("Comparison was interrupted. Please try again.");
        } catch (ExecutionException ex) {
          statusLabel.setText("The comparison failed unexpectedly. Please try again.");
        }
      }
    }.execute();
  }

  private void render(CompareState state) {
    if (state.hasError()) {
      statusLabel.setText(state.getMessage());
      tableModel.setRowCount(0);
      chart.setRows(List.of());
      firstBuildingLabel.setText(" ");
      secondBuildingLabel.setText(" ");
      firstBenchmarkLabel.setText(" ");
      secondBenchmarkLabel.setText(" ");
      summaryLabel.setText(" ");
      return;
    }
    CompareOutputData output = state.getComparison();
    if (output == null) {
      statusLabel.setText(state.getMessage());
      return;
    }

    statusLabel.setText(state.getMessage());
    CompareBuildingData first = output.getFirstBuilding();
    CompareBuildingData second = output.getSecondBuilding();
    firstBuildingLabel.setText(buildingDescription("Building 1", first));
    secondBuildingLabel.setText(buildingDescription("Building 2", second));
    firstBenchmarkLabel.setText(benchmarkDescription("Building 1", first.getWardBenchmark()));
    secondBenchmarkLabel.setText(benchmarkDescription("Building 2", second.getWardBenchmark()));
    summaryLabel.setText("Summary: " + output.getSummary());

    tableModel.setRowCount(0);
    List<EvaluationComparisonRow> rows = output.getEvaluationRows();
    for (int i = 0; i < rows.size(); i++) {
      EvaluationComparisonRow row = rows.get(i);
      if (i > 0) {
        addMetricRow("", "", ""); // spacer between evaluation pairs
      }
      addMetricRow("Evaluation year",
              display(row.getFirstYear()), display(row.getSecondYear()));
      addMetricRow("Current score",
              displayScore(row.getFirstCurrentScore()),
              displayScore(row.getSecondCurrentScore()));
      addMetricRow("Proactive score",
              displayScore(row.getFirstProactiveScore()),
              displayScore(row.getSecondProactiveScore()));
      addMetricRow("Reactive score",
              displayScore(row.getFirstReactiveScore()),
              displayScore(row.getSecondReactiveScore()));
      addMetricRow("Current difference", display(row.getCurrentScoreDifference()), "");
      addMetricRow("Proactive difference", display(row.getProactiveScoreDifference()), "");
      addMetricRow("Reactive difference", display(row.getReactiveScoreDifference()), "");
    }
    chart.setRows(rows);
    if (output.isYearMismatch()) {
      statusLabel.setText(statusLabel.getText()
              + " WARNING: the buildings have no overlapping evaluation years.");
    }
  }

  private void addMetricRow(String metric, String first, String second) {
    tableModel.addRow(new Object[] {metric, first, second});
  }

  private static String buildingDescription(String label, CompareBuildingData building) {
    if (!building.hasEvaluationData()) {
      return label + ": " + building.getAddress() + " (RSN " + building.getRsn()
              + ") — INSUFFICIENT DATA: no evaluation history is available.";
    }
    return label + ": " + building.getAddress() + " (RSN " + building.getRsn()
            + "), latest evaluation " + display(building.getLatestYear()) + ", score "
            + displayScore(building.getLatestCurrentScore()) + ", "
            + building.getEvaluationCount() + " evaluation(s).";
  }

  private static String benchmarkDescription(String label, WardBenchmarkData benchmark) {
    if (benchmark == null || !benchmark.isAvailable()) {
      String reason = benchmark == null ? "Benchmark unavailable." : benchmark.getMessage();
      return label + " ward benchmark: Not available. " + reason;
    }
    return label + " ward benchmark (ward " + benchmark.getWard() + "): average "
            + String.format("%.1f", benchmark.getAverageCurrentScore()) + "/100 across "
            + benchmark.getPeerBuildingCount() + " peer buildings; building is "
            + formatDifference(benchmark.getDifferenceFromAverage()) + " the average.";
  }

  private static String formatDifference(Double difference) {
    if (difference == null) {
      return "not comparable to";
    }
    if (difference > 0) {
      return String.format("%.1f points above", difference);
    }
    if (difference < 0) {
      return String.format("%.1f points below", Math.abs(difference));
    }
    return "equal to";
  }

  private static String display(Integer value) {
    return value == null ? "N/A" : value.toString();
  }

  private static String displayScore(Integer value) {
    return value == null ? "N/A" : value + "/100";
  }

  /** Line chart of current scores, plotted by evaluation year on a shared axis. */
  private static final class ScoreChart extends JPanel {
    private static final Color FIRST_COLOR = new Color(35, 105, 190);
    private static final Color SECOND_COLOR = new Color(190, 95, 35);
    private List<EvaluationComparisonRow> rows = List.of();

    private ScoreChart() {
      setPreferredSize(new Dimension(600, 230));
      setMinimumSize(new Dimension(300, 180));
      setBorder(BorderFactory.createTitledBorder("Current evaluation scores"));
    }

    private void setRows(List<EvaluationComparisonRow> newRows) {
      rows = new ArrayList<>(newRows);
      repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      Graphics2D g = (Graphics2D) graphics.create();
      try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Insets in = getInsets();
        int left = in.left + 40;
        int right = getWidth() - in.right - 24;
        int top = in.top + 16;
        int bottom = getHeight() - in.bottom - 42;

        List<int[]> firstPoints = points(true);
        List<int[]> secondPoints = points(false);

        drawGrid(g, left, right, top, bottom);
        if (firstPoints.isEmpty() && secondPoints.isEmpty()) {
          g.setColor(UiTheme.MUTED);
          g.drawString("No paired scores are available to chart.", left + 12, top + 24);
          return;
        }

        int minYear = Integer.MAX_VALUE;
        int maxYear = Integer.MIN_VALUE;
        for (List<int[]> series : List.of(firstPoints, secondPoints)) {
          for (int[] point : series) {
            minYear = Math.min(minYear, point[0]);
            maxYear = Math.max(maxYear, point[0]);
          }
        }

        drawYearLabels(g, left, right, bottom, minYear, maxYear, firstPoints, secondPoints);
        drawSeries(g, firstPoints, FIRST_COLOR, left, right, top, bottom, minYear, maxYear);
        drawSeries(g, secondPoints, SECOND_COLOR, left, right, top, bottom, minYear, maxYear);

        int legendY = getHeight() - in.bottom - 8;
        g.setColor(FIRST_COLOR);
        g.drawString("Building 1", left, legendY);
        g.setColor(SECOND_COLOR);
        g.drawString("Building 2", left + 100, legendY);
      } finally {
        g.dispose();
      }
    }

    private void drawGrid(Graphics2D g, int left, int right, int top, int bottom) {
      FontMetrics fm = g.getFontMetrics();
      for (int score = 0; score <= 100; score += 20) {
        int y = bottom - (bottom - top) * score / 100;
        g.setColor(UiTheme.BORDER);
        g.drawLine(left, y, right, y);
        String label = String.valueOf(score);
        g.setColor(UiTheme.MUTED);
        g.drawString(label, left - 8 - fm.stringWidth(label), y + fm.getAscent() / 2 - 2);
      }
      g.setColor(UiTheme.MUTED);
      g.drawLine(left, top, left, bottom);
      g.drawLine(left, bottom, right, bottom);
    }

    /** Returns {year, score} pairs for one building, sorted by year. */
    private List<int[]> points(boolean first) {
      List<int[]> result = new ArrayList<>();
      for (EvaluationComparisonRow row : rows) {
        Integer year = first ? row.getFirstYear() : row.getSecondYear();
        Integer score = first ? row.getFirstCurrentScore() : row.getSecondCurrentScore();
        if (year != null && score != null) {
          result.add(new int[] {year, score});
        }
      }
      result.sort(Comparator.comparingInt(point -> point[0]));
      return result;
    }

    /** Maps a year onto the shared horizontal axis so both buildings use the same scale. */
    private static int xposFor(int year, int left, int right, int minYear, int maxYear) {
      if (minYear == maxYear) {
        return (left + right) / 2;
      }
      return left + (right - left) * (year - minYear) / (maxYear - minYear);
    }

    private void drawYearLabels(Graphics2D g, int left, int right, int bottom,
                                int minYear, int maxYear, List<int[]> firstPoints,
                                List<int[]> secondPoints) {
      FontMetrics fm = g.getFontMetrics();
      TreeSet<Integer> years = new TreeSet<>();
      for (List<int[]> series : List.of(firstPoints, secondPoints)) {
        for (int[] point : series) {
          years.add(point[0]);
        }
      }
      g.setColor(UiTheme.MUTED);
      int lastLabelX = left - 1000; // sentinel far left of the axis, avoids integer overflow
      for (int year : years) {
        int x = xposFor(year, left, right, minYear, maxYear);
        if (x - lastLabelX < 40) {
          continue; // skip labels that would overlap
        }
        String label = String.valueOf(year);
        g.drawLine(x, bottom, x, bottom + 4);
        g.drawString(label, x - fm.stringWidth(label) / 2, bottom + 18);
        lastLabelX = x;
      }
    }

    private void drawSeries(Graphics2D g, List<int[]> series, Color color,
                            int left, int right, int top, int bottom, int minYear, int maxYear) {
      g.setColor(color);
      int previousX = -1;
      int previousY = -1;
      for (int[] point : series) {
        int x = xposFor(point[0], left, right, minYear, maxYear);
        int y = bottom - (bottom - top) * Math.max(0, Math.min(100, point[1])) / 100;
        if (previousX >= 0) {
          g.drawLine(previousX, previousY, x, y);
        }
        g.fillOval(x - 4, y - 4, 8, 8);
        previousX = x;
        previousY = y;
      }
    }
  }

  /** Refreshes the comparison screen when its navigation card becomes visible. */
  @Override
  public void onShown() {
    revalidate();
    repaint();
  }
}