package view;

import interface_adapter.compare.CompareController;
import interface_adapter.compare.CompareState;
import interface_adapter.compare.CompareViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import use_case.compare.CompareBuildingData;
import use_case.compare.CompareOutputData;
import use_case.compare.EvaluationComparisonRow;
import use_case.compare.WardBenchmarkData;

/** Displays the comparison of two buildings without owning comparison business rules. */
public final class CompareView extends JPanel {
  private final CompareController controller;
  private final JLabel statusLabel = new JLabel("Select two buildings from Building history.");
  private final JLabel titleLabel = new JLabel("Building comparison");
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

  /** Creates the comparison screen and subscribes it to comparison state updates. */
  public CompareView(CompareController controller, CompareViewModel viewModel) {
    this.controller = controller;
    setLayout(new BorderLayout(10, 10));
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

    titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));
    JPanel header = new JPanel(new BorderLayout());
    header.add(titleLabel, BorderLayout.NORTH);
    header.add(statusLabel, BorderLayout.CENTER);
    add(header, BorderLayout.NORTH);

    JTable table = new JTable(tableModel);
    table.setFillsViewportHeight(true);
    table.setRowHeight(24);
    table.getTableHeader().setReorderingAllowed(false);
    table.setPreferredScrollableViewportSize(new Dimension(600, 200));
    table.getColumnModel().getColumn(0).setPreferredWidth(160);

    JPanel details = new JPanel();
    details.setLayout(new javax.swing.BoxLayout(details, javax.swing.BoxLayout.Y_AXIS));
    for (JLabel label : List.of(firstBuildingLabel, secondBuildingLabel,
            firstBenchmarkLabel, secondBenchmarkLabel, summaryLabel)) {
      label.setAlignmentX(LEFT_ALIGNMENT);
      label.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
      details.add(label);
    }

    JPanel body = new JPanel(new BorderLayout(8, 8));
    body.add(new JScrollPane(table), BorderLayout.NORTH);
    body.add(chart, BorderLayout.CENTER);
    body.add(details, BorderLayout.SOUTH);
    add(body, BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(event -> {
      if (CompareViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
        CompareState state = (CompareState) event.getNewValue();
        SwingUtilities.invokeLater(() -> render(state));
      }
    });
  }

  /** Starts a comparison in the background so the Swing event thread remains responsive. */
  public void compare(String firstRsn, String secondRsn) {
    statusLabel.setText("Comparing buildings " + firstRsn + " and " + secondRsn + "...");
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
        controller.compare(firstRsn, secondRsn);
        return null;
      }

      @Override
      protected void done() {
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
              displayScore(row.getFirstCurrentScore()), displayScore(row.getSecondCurrentScore()));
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

  /** Simple line chart for current scores across aligned evaluation rows. */
  private static final class ScoreChart extends JPanel {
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
        int left = 48;
        int right = getWidth() - 24;
        int top = 24;
        int bottom = getHeight() - 42;
        g.setColor(Color.GRAY);
        g.drawLine(left, top, left, bottom);
        g.drawLine(left, bottom, right, bottom);
        for (int score = 0; score <= 100; score += 20) {
          int y = bottom - (bottom - top) * score / 100;
          g.drawString(String.valueOf(score), 12, y + 5);
          g.drawLine(left - 3, y, right, y);
        }
        List<int[]> firstPoints = points(true);
        List<int[]> secondPoints = points(false);
        if (firstPoints.isEmpty() && secondPoints.isEmpty()) {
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
        g.setColor(Color.GRAY);
        drawYearLabels(g, left, right, bottom, minYear, maxYear, firstPoints, secondPoints);
        drawSeries(g, firstPoints, new Color(35, 105, 190),
                left, right, top, bottom, minYear, maxYear);
        drawSeries(g, secondPoints, new Color(190, 95, 35),
                left, right, top, bottom, minYear, maxYear);
        g.setColor(new Color(35, 105, 190));
        g.drawString("Building 1", left + 8, getHeight() - 12);
        g.setColor(new Color(190, 95, 35));
        g.drawString("Building 2", left + 100, getHeight() - 12);
      } finally {
        g.dispose();
      }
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
      TreeSet<Integer> years = new TreeSet<>();
      for (List<int[]> series : List.of(firstPoints, secondPoints)) {
        for (int[] point : series) {
          years.add(point[0]);
        }
      }
      int lastLabelX = -1000;
      for (int year : years) {
        int x = xposFor(year, left, right, minYear, maxYear);
        if (x - lastLabelX < 36) {
          continue; // skip labels that would overlap
        }
        g.drawLine(x, bottom, x, bottom + 4);
        g.drawString(String.valueOf(year), x - 14, bottom + 18);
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
}