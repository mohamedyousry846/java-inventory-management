package portfolio;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;

public final class InventoryApp {
    private InventoryApp() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(InventoryApp::openWindow);
    }

    static void configureAppearance() {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 14));
    }

    private static void openWindow() {
        configureAppearance();
        JFrame window = new JFrame("Product inventory");
        try {
            InventoryStore store = new InventoryStore("jdbc:h2:./data/inventory");
            try {
                attachEditor(window, store);
            } catch (SQLException | RuntimeException failure) {
                try {
                    store.close();
                } catch (SQLException closeFailure) {
                    failure.addSuppressed(closeFailure);
                }
                throw failure;
            }
        } catch (SQLException | RuntimeException failure) {
            window.dispose();
            showError(failure);
        }
    }

    private static void attachEditor(JFrame window, InventoryStore store) throws SQLException {
        window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                try {
                    store.close();
                } catch (SQLException failure) {
                    showError(failure);
                }
            }
        });
        window.setContentPane(new InventoryPanel(store, product ->
                JOptionPane.showConfirmDialog(window,
                        "Delete “" + product.name() + "” from inventory?", "Delete product",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION));
        window.setMinimumSize(new Dimension(910, 560));
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private static void showError(Exception failure) {
        System.err.println("Inventory session failure (" + failure.getClass().getSimpleName() + ")");
        JOptionPane.showMessageDialog(null,
                "Check that the data folder is writable and no other instance is running.",
                "Inventory database unavailable", JOptionPane.ERROR_MESSAGE);
    }
}
