package view;

import entity.Building;
import interface_adapter.load_favourites.LoadFavouritesController;
import interface_adapter.load_favourites.LoadFavouritesState;
import interface_adapter.load_favourites.LoadFavouritesViewModel;
import java.awt.BorderLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/** Displays saved favourite buildings and their details. */
public class FavouritesPanel extends JPanel {

    private final LoadFavouritesController controller;

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[] {
                            "Building ID", "Address", "Ward", "Latest Score", "Year"
                    }, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable table = new JTable(tableModel);
    private final JButton loadButton = new JButton("Load Favourites");
    private final JLabel statusLabel =
            new JLabel("Click Load Favourites to view saved buildings.");

    /** Creates the favourites panel. */
    public FavouritesPanel(
            LoadFavouritesController controller,
            LoadFavouritesViewModel viewModel) {

        this.controller = controller;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel topPanel = new JPanel();
        topPanel.add(loadButton);

        table.setFillsViewportHeight(true);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        loadButton.addActionListener(event -> loadFavourites());

        viewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                LoadFavouritesState state =
                        (LoadFavouritesState) event.getNewValue();

                SwingUtilities.invokeLater(() -> render(state));
            }
        });
    }

    /** Loads favourites without blocking the Swing interface. */
    private void loadFavourites() {
        loadButton.setEnabled(false);
        statusLabel.setText("Loading favourites...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.execute();
                return null;
            }

            @Override
            protected void done() {
                loadButton.setEnabled(true);

                try {
                    get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Loading was interrupted.");
                } catch (ExecutionException ex) {
                    statusLabel.setText(
                            "Could not load building details.");
                }
            }
        }.execute();
    }

    /** Formats the ward number and its name. */
    private static String wardLabel(Building building) {
        if (building.getWardName().isBlank()) {
            return building.getWard();
        }

        return building.getWard() + " - " + building.getWardName();
    }


    /** Displays saved IDs and their retrieved building information. */
    private void render(LoadFavouritesState state) {
        tableModel.setRowCount(0);

        if (state.isSuccess()) {
            Map<String, Building> buildingsByRsn = new HashMap<>();

            for (Building building : state.getBuildings()) {
                buildingsByRsn.put(building.getRsn(), building);
            }

            for (String rsn : state.getFavourites()) {
                Building building = buildingsByRsn.get(rsn);


                if (building == null) {
                    tableModel.addRow(new Object[] {
                            rsn, "Details unavailable", "-", "-", "-"
                    });
                } else {
                    String year = building.getLatestEvaluation()
                            .map(evaluation -> String.valueOf(evaluation.getYear()))
                            .orElse("-");

                    String score = building.getLatestEvaluation()
                            .map(evaluation -> evaluation.getCurrentScore())
                            .map(value -> value + "/100")
                            .orElse("N/A");

                    tableModel.addRow(new Object[] {
                            rsn,
                            building.getAddress(),
                            wardLabel(building),
                            score,
                            year
                    });
                }

            }
        }

        statusLabel.setText(state.getMessage());
    }
}
