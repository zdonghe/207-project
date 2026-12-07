package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Landing page with a direct search entry point. */
public final class HomeView extends JPanel implements Screen {
  private static final int COLUMN_WIDTH = 620;

  private final JTextField searchField = new JTextField();

  /**
   * Creates the home screen.
   *
   * @param navigate opens a named screen
   * @param search runs a building query on the search screen
   */
  public HomeView(Consumer<String> navigate, Consumer<String> search) {
    setLayout(new GridBagLayout());
    setBackground(UiTheme.BACKGROUND);
    setBorder(BorderFactory.createEmptyBorder(
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING,
        UiTheme.PAGE_PADDING, UiTheme.PAGE_PADDING));

    JPanel column = new JPanel();
    column.setOpaque(false);
    column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

    JLabel logo = new JLabel(new LogoIcon(96));
    logo.setAlignmentX(Component.CENTER_ALIGNMENT);
    JLabel title = new JLabel("RentSafeTO Explorer");
    title.setFont(UiTheme.font(Font.BOLD, 32));
    title.setForeground(UiTheme.TEXT);
    title.setAlignmentX(Component.CENTER_ALIGNMENT);
    JLabel subtitle = new JLabel("Toronto rental building evaluations.");
    subtitle.setFont(UiTheme.font(Font.PLAIN, 15));
    subtitle.setForeground(UiTheme.MUTED);
    subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
    subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

    JPanel searchCard = buildSearchCard(searchField, search);
    searchCard.setPreferredSize(new Dimension(COLUMN_WIDTH, searchCard.getPreferredSize().height));

    JButton favourites = UiTheme.linkButton("View saved favourites");
    favourites.setAlignmentX(Component.CENTER_ALIGNMENT);
    favourites.addActionListener(event -> navigate.accept("favourites"));

    column.add(logo);
    column.add(Box.createVerticalStrut(12));
    column.add(title);
    column.add(subtitle);
    column.add(Box.createVerticalStrut(26));
    column.add(searchCard);
    column.add(Box.createVerticalStrut(12));
    column.add(favourites);

    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = 0;
    constraints.weightx = 1;
    constraints.weighty = 1;
    constraints.anchor = GridBagConstraints.CENTER;
    add(column, constraints);
  }

  /** Focuses the search field when the screen is shown. */
  @Override
  public void onShown() {
    SwingUtilities.invokeLater(searchField::requestFocusInWindow);
  }

  private static JPanel buildSearchCard(JTextField field, Consumer<String> search) {
    JPanel card = UiTheme.card(new BorderLayout(0, 10));
    card.setAlignmentX(Component.CENTER_ALIGNMENT);

    field.setFont(UiTheme.font(Font.PLAIN, 14));
    field.putClientProperty("JTextField.placeholderText", "Address, ward, or building ID");
    field.putClientProperty("JTextField.showClearButton", true);
    field.getAccessibleContext().setAccessibleName("Building search");

    JButton searchButton = UiTheme.primaryButton("Search");
    JPanel row = new JPanel(new BorderLayout(10, 0));
    row.setOpaque(false);
    row.add(field, BorderLayout.CENTER);
    row.add(searchButton, BorderLayout.EAST);

    Runnable submit = () -> {
      String query = field.getText().trim();
      if (query.isEmpty()) {
        field.requestFocusInWindow();
      } else {
        search.accept(query);
      }
    };
    searchButton.addActionListener(event -> submit.run());
    field.addActionListener(event -> submit.run());

    card.add(row, BorderLayout.CENTER);
    return card;
  }
}
