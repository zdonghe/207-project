package view;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.Timer;
import javax.swing.plaf.LayerUI;

/** Fades a screen in from the application background when it is shown. */
final class FadeLayer extends LayerUI<JComponent> {
  private static final int DURATION_MS = 180;
  private static final int FRAME_MS = 16;

  private Timer animator;
  private float alpha;

  void fadeIn(JLayer<?> layer) {
    if (animator != null) {
      animator.stop();
    }
    if (!Motion.enabled() || !layer.isShowing()) {
      alpha = 0f;
      layer.repaint();
      return;
    }
    alpha = 1f;
    final long start = System.nanoTime();
    final Timer timer = new Timer(FRAME_MS, null);
    timer.addActionListener(event -> {
      float progress = Math.min(
          1f, (System.nanoTime() - start) / 1_000_000f / DURATION_MS);
      alpha = 1f - Motion.easeOutCubic(progress);
      layer.repaint();
      if (progress >= 1f) {
        timer.stop();
        alpha = 0f;
        layer.repaint();
      }
    });
    animator = timer;
    timer.start();
  }

  @Override
  public void paint(Graphics graphics, JComponent component) {
    super.paint(graphics, component);
    if (alpha <= 0f) {
      return;
    }
    Graphics2D g2 = (Graphics2D) graphics.create();
    g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
    g2.setColor(UiTheme.BACKGROUND);
    g2.fillRect(0, 0, component.getWidth(), component.getHeight());
    g2.dispose();
  }
}
