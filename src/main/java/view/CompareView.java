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
import java.util.List;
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
      new Object[] {"Building 1 year", "Building 2 year",
          "Building 1 current", "Building 2 current", "Current difference",
          "Building 1 proactive", "Building 2 proactive", "Proactive difference",
          "Building 1 reactive", "Building 2 reactive", "Reactive difference"}, 0) {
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
    for (EvaluationComparisonRow row : output.getEvaluationRows()) {
      tableModel.addRow(new Object[] {
          display(row.getFirstYear()), display(row.getSecondYear()),
          displayScore(row.getFirstCurrentScore()), displayScore(row.getSecondCurrentScore()),
          display(row.getCurrentScoreDifference()),
          displayScore(row.getFirstProactiveScore()), displayScore(row.getSecondProactiveScore()),
          display(row.getProactiveScoreDifference()),
          displayScore(row.getFirstReactiveScore()), displayScore(row.getSecondReactiveScore()),
          display(row.getReactiveScoreDifference())
      });
    }
    chart.setRows(output.getEvaluationRows());
    if (output.isYearMismatch()) {
      statusLabel.setText(statusLabel.getText()
          + " WARNING: the buildings have no overlapping evaluation years.");
    }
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
        if (rows.isEmpty()) {
          g.drawString("No paired scores are available to chart.", left + 12, top + 24);
          return;
        }
        drawSeries(g, left, right, top, bottom, true);
        drawSeries(g, left, right, top, bottom, false);
        g.setColor(new Color(35, 105, 190));
        g.drawString("Building 1", left + 8, getHeight() - 12);
        g.setColor(new Color(190, 95, 35));
        g.drawString("Building 2", left + 100, getHeight() - 12);
      } finally {
        g.dispose();
      }
    }

    private void drawSeries(
        Graphics2D g, int left, int right, int top, int bottom, boolean first) {
      g.setColor(first ? new Color(35, 105, 190) : new Color(190, 95, 35));
      int previousX = -1;
      int previousY = -1;
      for (int i = 0; i < rows.size(); i++) {
        EvaluationComparisonRow row = rows.get(i);
        Integer score = first ? row.getFirstCurrentScore() : row.getSecondCurrentScore();
        if (score == null) {
          previousX = -1;
          previousY = -1;
          continue;
        }
        int x = rows.size() == 1 ? (left + right) / 2
            : left + (right - left) * i / (rows.size() - 1);
        int y = bottom - (bottom - top) * Math.max(0, Math.min(100, score)) / 100;
        if (previousX >= 0) {
          g.drawLine(previousX, previousY, x, y);
        }
        g.fillOval(x - 4, y - 4, 8, 8);
        String year = display(first ? row.getFirstYear() : row.getSecondYear());
        g.drawString(year, x - 14, bottom + 18);
        previousX = x;
        previousY = y;
      }
    }
  }
}
