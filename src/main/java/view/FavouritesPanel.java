package view;

import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesState;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/** Displays the user's saved favourite buildings. */
public class FavouritesPanel extends JPanel {

    private final LoadFavouritesController controller;
    private final LoadFavouritesViewModel viewModel;

    private final DefaultListModel<String> listModel =
            new DefaultListModel<>();

    private final JList<String> favouritesList =
            new JList<>(listModel);

    private final JButton loadButton =
            new JButton("Load Favourites");

    private final JLabel statusLabel =
            new JLabel("Click Load Favourites to view saved buildings.");

    /** Creates the favourites panel. */
    public FavouritesPanel(
            LoadFavouritesController controller,
            LoadFavouritesViewModel viewModel) {

        this.controller = controller;
        this.viewModel = viewModel;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel topPanel = new JPanel();
        topPanel.add(loadButton);

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(favouritesList), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        // Load favourites when the button is clicked.
        loadButton.addActionListener(event -> controller.execute());

        // Update the screen when the ViewModel changes.
        viewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                SwingUtilities.invokeLater(
                        () -> render(viewModel.getState()));
            }
        });
    }

    /** Updates the displayed favourites. */
    private void render(LoadFavouritesState state) {
        listModel.clear();

        if (state.isSuccess()) {
            for (String rsn : state.getFavourites()) {
                listModel.addElement(rsn);
            }
        }

        statusLabel.setText(state.getMessage());
    }
}
