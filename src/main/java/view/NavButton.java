package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Sidebar navigation button with an animated active and hover state. */
final class NavButton extends JButton {
  private static final Color HOVER_BACKGROUND = UiTheme.NAV_HOVER;
  private static final Color ACTIVE_HOVER_BACKGROUND = UiTheme.CARD;
  private static final int ANIMATION_MS = 130;
  private static final int FRAME_MS = 16;

  private boolean active;
  private boolean hovered;
  private Color background = UiTheme.NAVY;
  private Color foreground = UiTheme.NAV_TEXT;
  private Timer animator;

  NavButton(String text) {
    super(text);
    setFont(UiTheme.font(Font.PLAIN, 13));
    setForeground(UiTheme.NAV_TEXT);
    setHorizontalAlignment(SwingConstants.LEFT);
    setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
    setAlignmentX(LEFT_ALIGNMENT);
    setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
    setFocusPainted(false);
    setBorderPainted(false);
    setContentAreaFilled(false);
    setOpaque(false);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    addMouseListener(new MouseAdapter() {
      @Override
      public void mouseEntered(MouseEvent event) {
        hovered = true;
        updateColors();
      }

      @Override
      public void mouseExited(MouseEvent event) {
        hovered = false;
        updateColors();
      }
    });
  }

  void setActive(boolean active) {
    if (this.active == active) {
      return;
    }
    this.active = active;
    setFont(UiTheme.font(active ? Font.BOLD : Font.PLAIN, 13));
    updateColors();
  }

  private void updateColors() {
    final Color targetBackground;
    if (active) {
      targetBackground = hovered ? ACTIVE_HOVER_BACKGROUND : UiTheme.BACKGROUND;
    } else {
      targetBackground = hovered ? HOVER_BACKGROUND : UiTheme.NAVY;
    }
    final Color targetForeground;
    if (active) {
      targetForeground = UiTheme.NAVY;
    } else {
      targetForeground = hovered ? Color.WHITE : UiTheme.NAV_TEXT;
    }
    animateTo(targetBackground, targetForeground);
  }

  private void animateTo(Color targetBackground, Color targetForeground) {
    if (animator != null) {
      animator.stop();
    }
    final Color fromBackground = background;
    final Color fromForeground = foreground;
    if (!Motion.enabled()
        || (fromBackground.equals(targetBackground) && fromForeground.equals(targetForeground))) {
      background = targetBackground;
      foreground = targetForeground;
      setForeground(foreground);
      repaint();
      return;
    }
    final long start = System.nanoTime();
    final Timer timer = new Timer(FRAME_MS, null);
    timer.addActionListener(event -> {
      float progress = Math.min(
          1f, (System.nanoTime() - start) / 1_000_000f / ANIMATION_MS);
      float eased = Motion.easeOutCubic(progress);
      background = Motion.blend(fromBackground, targetBackground, eased);
      foreground = Motion.blend(fromForeground, targetForeground, eased);
      setForeground(foreground);
      repaint();
      if (progress >= 1f) {
        timer.stop();
        background = targetBackground;
        foreground = targetForeground;
        setForeground(foreground);
        repaint();
      }
    });
    animator = timer;
    timer.start();
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    Graphics2D g2 = (Graphics2D) graphics.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setColor(background);
    g2.fillRoundRect(0, 0, getWidth(), getHeight(), UiTheme.CONTROL_ARC, UiTheme.CONTROL_ARC);
    if (active) {
      g2.setColor(UiTheme.ACCENT);
      g2.fillRect(0, 0, 4, getHeight());
    }
    if (isFocusOwner()) {
      g2.setColor(active ? UiTheme.NAVY : new Color(255, 255, 255, 170));
      g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3,
          UiTheme.CONTROL_ARC, UiTheme.CONTROL_ARC);
    }
    g2.dispose();
    super.paintComponent(graphics);
  }
}
