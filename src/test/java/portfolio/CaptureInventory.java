package portfolio;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

/** Reproduce the README images from the real panel and a temporary in-memory database. */
public final class CaptureInventory {
    private CaptureInventory() {}

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            InventoryApp.configureAppearance();
            try (var store = new InventoryStore("jdbc:h2:mem:preview")) {
                add(store, "Notebook", 8, "2.50");
                add(store, "USB-C cable", 0, "9.90");
                add(store, "Desk lamp", 4, "22.90");
                add(store, "Pencil set", 18, "3.75");
                add(store, "A4 paper", 5, "6.25");
                add(store, "USB-C adapter", 0, "14.00");
                add(store, "Laptop stand", 3, "28.00");
                add(store, "Desk mat", 10, "12.50");
                var panel = new InventoryPanel(store, product -> false);
                panel.setSize(1040, 620);
                panel.table.setRowSelectionInterval(0, 0);
                capture(panel, "inventory.png");
                panel.search.setText("USB");
                panel.emptyOnly.doClick(0);
                panel.table.setRowSelectionInterval(0, 0);
                capture(panel, "inventory-filter.png");
            } catch (IOException | SQLException failure) {
                throw new IllegalStateException(failure);
            }
        });
    }

    private static void add(InventoryStore store, String name, int units, String price)
            throws SQLException {
        store.add(new Product(0, name, units, new BigDecimal(price)));
    }

    private static void layout(Container node) {
        node.doLayout();
        for (var child : node.getComponents()) {
            if (child instanceof Container container) {
                layout(container);
            }
        }
    }

    private static void capture(InventoryPanel panel, String file) throws IOException {
        layout(panel);
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        try {
            panel.paint(g);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", new File(file));
    }
}
