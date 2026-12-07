package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;

/** A flat square button with hover, pressed, focus, and disabled states. */
final class SquareButton extends JButton {
  enum Kind {
    PRIMARY,
    SECONDARY
  }

  private final Color background;
  private final Color hoverBackground;
  private final Color pressedBackground;
  private final Color disabledBackground;
  private final Color normalForeground;
  private final Color disabledForeground;
  private final Color borderColor;

  SquareButton(String text, Kind kind) {
    super(text);
    if (kind == Kind.PRIMARY) {
      background = UiTheme.NAVY;
      hoverBackground = UiTheme.PRIMARY_HOVER;
      pressedBackground = UiTheme.PRIMARY_PRESSED;
      disabledBackground = UiTheme.BORDER;
      normalForeground = Color.WHITE;
      disabledForeground = UiTheme.NAV_TEXT;
      borderColor = null;
    } else {
      background = UiTheme.CARD;
      hoverBackground = UiTheme.BACKGROUND;
      pressedBackground = UiTheme.SECONDARY_PRESSED;
      disabledBackground = UiTheme.CARD;
      normalForeground = UiTheme.NAVY;
      disabledForeground = UiTheme.BORDER;
      borderColor = UiTheme.BORDER;
    }
    setUI(new BasicButtonUI());
    setFont(UiTheme.font(Font.BOLD, 13));
    setForeground(normalForeground);
    setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
    setContentAreaFilled(false);
    setBorderPainted(false);
    setOpaque(false);
    setFocusPainted(false);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setRolloverEnabled(true);
  }

  @Override
  public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    setForeground(enabled ? normalForeground : disabledForeground);
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    Graphics2D g2 = (Graphics2D) graphics.create();
    Color fill;
    if (!isEnabled()) {
      fill = disabledBackground;
    } else if (getModel().isPressed()) {
      fill = pressedBackground;
    } else if (getModel().isRollover()) {
      fill = hoverBackground;
    } else {
      fill = background;
    }
    g2.setColor(fill);
    g2.fillRect(0, 0, getWidth(), getHeight());
    if (borderColor != null) {
      g2.setColor(isEnabled() ? borderColor : UiTheme.BORDER);
      g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
    }
    if (isFocusOwner()) {
      g2.setColor(UiTheme.ACCENT);
      g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
    }
    g2.dispose();
    super.paintComponent(graphics);
  }
}
