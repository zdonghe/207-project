package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayer;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Main application window with navigation and a card layout for screens.
 */
public final class MainFrame extends JFrame {
  private final CardLayout cardLayout = new CardLayout();
  private final JPanel cards = new JPanel(cardLayout);
  private final JPanel navItems = new JPanel();
  private final Map<String, JButton> navButtons = new HashMap<>();
  private final Map<String, JComponent> cardComponents = new HashMap<>();
  private final Map<String, FadeLayer> fadeOverlays = new HashMap<>();
  private final Map<String, JLayer<JComponent>> fadeLayers = new HashMap<>();
  private String activeCard;

  /**
   * Creates the main window and its navigation chrome.
   */
  public MainFrame() {
    super("RentSafeTO Explorer");
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
        .getMaximumWindowBounds();
    int width = Math.min(1180, Math.max(900, bounds.width - 40));
    int height = Math.min(760, Math.max(600, bounds.height - 40));
    setSize(width, height);
    setMinimumSize(new Dimension(Math.min(980, width), Math.min(640, height)));
    setLocationRelativeTo(null);
    setIconImage(new LogoIcon(64).toImage());
    setLayout(new BorderLayout());
    cards.setBackground(UiTheme.BACKGROUND);
    add(buildNavigation(), BorderLayout.WEST);
    add(cards, BorderLayout.CENTER);
  }

  /**
   * Registers a screen under a card name and adds its navigation button.
   */
  public void addCard(String name, String label, JComponent component) {
    FadeLayer fade = new FadeLayer();
    JLayer<JComponent> layer = new JLayer<>(component, fade);
    cardComponents.put(name, component);
    fadeOverlays.put(name, fade);
    fadeLayers.put(name, layer);
    cards.add(layer, name);
    navItems.add(navButton(label, name));
    navItems.add(Box.createVerticalStrut(6));
    navItems.revalidate();
    navItems.setMaximumSize(new Dimension(
        Integer.MAX_VALUE, navItems.getPreferredSize().height));
    navItems.repaint();
  }

  /**
   * Shows a registered card and marks its navigation button active.
   */
  public void showCard(String name) {
    if (name.equals(activeCard)) {
      return;
    }
    cardLayout.show(cards, name);
    activeCard = name;
    JButton activeButton = null;
    for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
      JButton button = entry.getValue();
      boolean active = entry.getKey().equals(name);
      if (button instanceof NavButton) {
        ((NavButton) button).setActive(active);
      }
      if (active) {
        activeButton = button;
      }
    }
    if (activeButton != null) {
      activeButton.requestFocusInWindow();
    }
    JComponent component = cardComponents.get(name);
    if (component instanceof Screen) {
      ((Screen) component).onShown();
    }
    FadeLayer fade = fadeOverlays.get(name);
    JLayer<JComponent> layer = fadeLayers.get(name);
    if (fade != null && layer != null) {
      fade.fadeIn(layer);
    }
  }

  private JPanel buildNavigation() {
    JPanel navigation = new JPanel();
    navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
    navigation.setBorder(BorderFactory.createEmptyBorder(20, 14, 18, 14));
    navigation.setPreferredSize(new Dimension(200, 0));
    navigation.setBackground(UiTheme.NAVY);

    navigation.add(buildBrand());
    navItems.setLayout(new BoxLayout(navItems, BoxLayout.Y_AXIS));
    navItems.setAlignmentX(Component.LEFT_ALIGNMENT);
    navItems.setOpaque(false);
    navigation.add(navItems);
    navigation.add(Box.createVerticalGlue());

    JLabel source = new JLabel("<html>Data: City of<br>Toronto Open Data</html>");
    source.setAlignmentX(Component.LEFT_ALIGNMENT);
    source.setFont(UiTheme.font(Font.PLAIN, 11));
    source.setForeground(UiTheme.NAV_TEXT);
    navigation.add(source);
    return navigation;
  }

  private JPanel buildBrand() {
    JPanel brand = new JPanel(new BorderLayout(10, 0));
    brand.setOpaque(false);
    brand.setAlignmentX(Component.LEFT_ALIGNMENT);
    brand.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));
    brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
    brand.add(new JLabel(new LogoIcon(40)), BorderLayout.WEST);

    JPanel words = new JPanel();
    words.setOpaque(false);
    words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
    JLabel name = new JLabel("RentSafeTO");
    name.setFont(UiTheme.font(Font.BOLD, 16));
    name.setForeground(Color.WHITE);
    JLabel subtitle = new JLabel("Explorer");
    subtitle.setFont(UiTheme.font(Font.PLAIN, 11));
    subtitle.setForeground(UiTheme.NAV_TEXT);
    words.add(name);
    words.add(subtitle);
    brand.add(words, BorderLayout.CENTER);
    return brand;
  }

  private JButton navButton(String label, String card) {
    JButton button = UiTheme.navButton(label);
    button.setHorizontalAlignment(SwingConstants.LEFT);
    button.addActionListener(event -> showCard(card));
    navButtons.put(card, button);
    return button;
  }
}
