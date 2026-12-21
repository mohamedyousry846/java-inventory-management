package portfolio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class InventoryPanelTest {
    @Test
    void editsAndDeletesTargetTheSelectedRowAfterSorting(@TempDir Path directory) throws Exception {
        String url = "jdbc:h2:" + directory.resolve("stock").toAbsolutePath();
        try (var store = new InventoryStore(url)) {
            store.add(new Product(0, "Pencil", 5, BigDecimal.ONE));
            SwingUtilities.invokeAndWait(() -> {
                var confirm = new AtomicBoolean(false);
                InventoryPanel panel;
                try {
                    panel = new InventoryPanel(store, product -> confirm.get());
                } catch (SQLException failure) {
                    throw new AssertionError(failure);
                }
                panel.name.setText("Notebook");
                panel.stock.setText("12");
                panel.price.setText("2,50");
                panel.save.doClick(0);
                assertEquals(2, panel.table.getRowCount());
                assertEquals(new BigDecimal("30.00"), panel.table.getValueAt(1, 4));

                panel.table.getRowSorter().toggleSortOrder(1);
                panel.table.setRowSelectionInterval(0, 0);
                assertEquals("Notebook", panel.name.getText());
                panel.stock.setText("8");
                panel.save.doClick(0);
                panel.refresh.doClick(0);
                assertEquals(new BigDecimal("20.00"), panel.table.getValueAt(0, 4));

                panel.table.setRowSelectionInterval(0, 0);
                panel.delete.doClick(0);
                assertEquals(2, panel.table.getRowCount());
                confirm.set(true);
                panel.delete.doClick(0);
                assertEquals(1, panel.table.getRowCount());
                assertFalse(panel.delete.isEnabled());

                panel.name.setText("Invalid");
                panel.stock.setText("-1");
                panel.price.setText("1.00");
                panel.save.doClick(0);
                assertEquals(1, panel.table.getRowCount());
            });
        }
        try (var reopened = new InventoryStore(url)) {
            assertEquals(1, reopened.list().size());
            assertEquals("Pencil", reopened.list().get(0).name());
            assertEquals(5, reopened.list().get(0).quantity());
        }
    }
}
