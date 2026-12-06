package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

/** Vector logo mark for RentSafeTO Explorer. */
public final class LogoIcon implements Icon {
  private static final Color LEGACY_TEAL = new Color(31, 122, 140);
  private static final Color LEGACY_NAVY = new Color(18, 59, 74);
  private static final Color LEGACY_AMBER = new Color(233, 180, 76);

  private final int size;

  /** Creates a logo at the requested square size. */
  public LogoIcon(int size) {
    this.size = size;
  }

  @Override
  public int getIconWidth() {
    return size;
  }

  @Override
  public int getIconHeight() {
    return size;
  }

  @Override
  public void paintIcon(Component component, Graphics graphics, int x, int y) {
    Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.translate(x, y);
    double scale = size / 64.0;
    g.scale(scale, scale);

    g.setColor(LEGACY_TEAL);
    g.fill(new RoundRectangle2D.Double(1, 1, 62, 62, 16, 16));
    g.setColor(LEGACY_NAVY);
    g.setStroke(new BasicStroke(1.2f));
    g.draw(new RoundRectangle2D.Double(1, 1, 62, 62, 16, 16));

    g.setColor(Color.WHITE);
    g.fill(new RoundRectangle2D.Double(13, 28, 11, 24, 2, 2));
    g.fill(new RoundRectangle2D.Double(27, 20, 12, 32, 2, 2));
    g.fill(new RoundRectangle2D.Double(42, 26, 9, 26, 2, 2));

    if (size >= 56) {
      g.setColor(LEGACY_NAVY);
      for (int row = 0; row < 4; row++) {
        int top = 31 + row * 5;
        g.fillRect(16, top, 3, 2);
        g.fillRect(30, top, 3, 2);
        g.fillRect(35, top, 3, 2);
        g.fillRect(44, top, 3, 2);
      }
    }

    g.setColor(LEGACY_NAVY);
    g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.draw(new Ellipse2D.Double(35, 26, 16, 16));
    g.setColor(LEGACY_AMBER);
    g.draw(new Line2D.Double(48, 38, 55, 45));

    Path2D.Double heart = new Path2D.Double();
    heart.moveTo(49, 19);
    heart.curveTo(47, 16, 43, 17, 43, 20);
    heart.curveTo(43, 23, 46, 25, 49, 28);
    heart.curveTo(52, 25, 55, 23, 55, 20);
    heart.curveTo(55, 17, 51, 16, 49, 19);
    g.fill(heart);

    g.dispose();
  }

  /** Returns the logo as an image for window icons and exports. */
  public BufferedImage toImage() {
    BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    paintIcon(null, graphics, 0, 0);
    graphics.dispose();
    return image;
  }
}
