package view;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/** Shared visual style for the application. */
public final class UiTheme {
  static final Color NAVY = new Color(0, 59, 109);
  static final Color ACCENT = new Color(102, 154, 204);
  static final Color BACKGROUND = new Color(236, 237, 242);
  static final Color CARD = Color.WHITE;
  static final Color TEXT = new Color(31, 42, 51);
  static final Color MUTED = new Color(103, 103, 103);
  static final Color BORDER = new Color(189, 189, 189);
  static final Color NAV_TEXT = new Color(236, 237, 242);
  static final Color ROW_ALT = new Color(246, 247, 249);
  static final Color SELECTION = new Color(217, 231, 245);
  static final Color NAV_HOVER = new Color(10, 76, 132);
  static final Color PRIMARY_HOVER = new Color(0, 47, 87);
  static final Color PRIMARY_PRESSED = new Color(0, 33, 61);
  static final Color SECONDARY_PRESSED = new Color(221, 224, 230);
  static final int PAGE_PADDING = 24;
  static final int CARD_ARC = 0;
  static final int CONTROL_ARC = 0;

  private static final String LINK_BUTTON_STYLE =
      "foreground: #003B6D; borderWidth: 0; focusWidth: 1; focusColor: #669ACC; arc: 0; "
          + "hoverBackground: #ECEDF2; pressedBackground: #DDE0E6;";

  private UiTheme() {
  }

  /** Installs the FlatLaf look and feel and shared UI defaults. */
  public static void install() {
    if (!FlatLightLaf.setup()) {
      System.err.println("FlatLaf could not be installed; using the system look and feel.");
      try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
      } catch (ReflectiveOperationException | UnsupportedLookAndFeelException exception) {
        System.err.println("Using the default look and feel: " + exception.getMessage());
      }
    }
    UIManager.put("Component.arc", 0);
    UIManager.put("Button.arc", 0);
    UIManager.put("TextComponent.arc", 0);
    UIManager.put("ProgressBar.arc", 0);
    UIManager.put("Component.focusWidth", 1);
    UIManager.put("Component.innerFocusWidth", 1);
    UIManager.put("Component.focusColor", ACCENT);
    UIManager.put("Component.borderColor", BORDER);
    UIManager.put("Component.disabledBorderColor", BORDER);
    UIManager.put("ScrollBar.width", 12);
    UIManager.put("ScrollBar.thumbArc", 999);
    UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
    UIManager.put("ScrollBar.trackArc", 999);
    UIManager.put("Table.showHorizontalLines", false);
    UIManager.put("Table.showVerticalLines", false);
    UIManager.put("defaultFont", font(Font.PLAIN, 13));
  }

  static Font font(int style, int size) {
    return new Font(Font.SANS_SERIF, style, size);
  }

  static JPanel pageHeader(String title) {
    return pageHeader(title, null);
  }

  static JPanel pageHeader(String title, String subtitle) {
    JPanel header = new JPanel();
    header.setOpaque(false);
    header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));
    JLabel titleLabel = new JLabel(title);
    titleLabel.setFont(font(Font.BOLD, 24));
    titleLabel.setForeground(TEXT);
    titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    header.add(titleLabel);
    if (subtitle != null && !subtitle.isBlank()) {
      JLabel subtitleLabel = new JLabel(subtitle);
      subtitleLabel.setFont(font(Font.PLAIN, 13));
      subtitleLabel.setForeground(MUTED);
      subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
      header.add(javax.swing.Box.createVerticalStrut(4));
      header.add(subtitleLabel);
    }
    header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
    return header;
  }

  static JPanel card(LayoutManager layout) {
    JPanel panel = new JPanel(layout);
    panel.setBackground(CARD);
    panel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER, 1),
        BorderFactory.createEmptyBorder(14, 16, 14, 16)));
    return panel;
  }

  static JButton primaryButton(String text) {
    return new SquareButton(text, SquareButton.Kind.PRIMARY);
  }

  static JButton secondaryButton(String text) {
    return new SquareButton(text, SquareButton.Kind.SECONDARY);
  }

  static JButton linkButton(String text) {
    JButton button = new JButton(text);
    button.putClientProperty("JButton.buttonType", "borderless");
    button.putClientProperty("FlatLaf.style", LINK_BUTTON_STYLE);
    button.setFont(font(Font.PLAIN, 13));
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    button.setMargin(new Insets(4, 8, 4, 8));
    return button;
  }

  static NavButton navButton(String text) {
    return new NavButton(text);
  }

  static JProgressBar progressBar() {
    JProgressBar bar = new JProgressBar();
    bar.setIndeterminate(true);
    bar.setBorderPainted(false);
    bar.setPreferredSize(new Dimension(72, 6));
    bar.getAccessibleContext().setAccessibleName("Loading");
    return bar;
  }

  static JPanel statusPanel(JLabel label, JProgressBar bar) {
    JPanel panel = new JPanel();
    panel.setOpaque(false);
    panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.X_AXIS));
    label.setFont(font(Font.PLAIN, 13));
    label.setForeground(MUTED);
    bar.setVisible(false);
    panel.add(bar);
    panel.add(javax.swing.Box.createHorizontalStrut(8));
    panel.add(label);
    return panel;
  }

  static void rightAlignColumns(JTable table, int... columns) {
    RightCellRenderer renderer = new RightCellRenderer();
    for (int column : columns) {
      if (column < table.getColumnModel().getColumnCount()) {
        table.getColumnModel().getColumn(column).setCellRenderer(renderer);
      }
    }
  }

  static void sizeColumns(JTable table, int... widths) {
    for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
      table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }
  }

  static void styleTable(JTable table) {
    table.setRowHeight(28);
    table.setFont(font(Font.PLAIN, 13));
    table.setBackground(CARD);
    table.setForeground(TEXT);
    table.setGridColor(BORDER);
    table.setShowVerticalLines(false);
    table.setIntercellSpacing(new Dimension(0, 1));
    table.setSelectionBackground(SELECTION);
    table.setSelectionForeground(TEXT);
    table.setFillsViewportHeight(true);
    table.setDefaultRenderer(Object.class, new BodyCellRenderer());
    final JTableHeader header = table.getTableHeader();
    header.setDefaultRenderer(new TableHeaderRenderer());
    header.setPreferredSize(new Dimension(0, 38));
    header.setReorderingAllowed(false);
  }

  private static final class TableHeaderRenderer extends JPanel implements TableCellRenderer {
    private final JLabel label = new JLabel();

    private TableHeaderRenderer() {
      super(new BorderLayout());
      setOpaque(true);
      setBackground(NAVY);
      label.setOpaque(false);
      label.setForeground(NAV_TEXT);
      label.setFont(font(Font.BOLD, 12));
      label.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
      add(label, BorderLayout.CENTER);
    }

    @Override
    public Component getTableCellRendererComponent(
        JTable table,
        Object value,
        boolean isSelected,
        boolean hasFocus,
        int row,
        int column) {
      label.setText(value == null ? "" : value.toString());
      return this;
    }
  }

  private static class BodyCellRenderer extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(
        JTable table,
        Object value,
        boolean isSelected,
        boolean hasFocus,
        int row,
        int column) {
      Component component = super.getTableCellRendererComponent(
          table, value, isSelected, hasFocus, row, column);
      setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
      if (!isSelected) {
        setBackground(row % 2 == 0 ? CARD : ROW_ALT);
      }
      return component;
    }
  }

  private static final class RightCellRenderer extends BodyCellRenderer {
    private RightCellRenderer() {
      setHorizontalAlignment(SwingConstants.RIGHT);
    }
  }
}
