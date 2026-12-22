package portfolio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class InventorySafetyTest {
    @TempDir Path temp;

    private InventoryStore open() throws SQLException {
        return new InventoryStore("jdbc:h2:" + temp.resolve("inventory").toAbsolutePath());
    }

    private static Product item(String name, int units) {
        return new Product(0, name, units, new BigDecimal("2.50"));
    }

    @Test
    void rejectsMalformedStockPricesAndControlCharacters() {
        for (String units : new String[]{"", "1.5", "-1", "2147483648", "+2"}) {
            assertThrows(IllegalArgumentException.class, () -> ProductInput.parse(0, "Item", units, "2"));
        }
        for (String price : new String[]{"", "1.005", "-1", "1e2", "2,5.1", "3,000.50"}) {
            assertThrows(IllegalArgumentException.class, () -> ProductInput.parse(0, "Item", "1", price));
        }
        assertThrows(IllegalArgumentException.class, () -> item("A\nB", 1));
    }

    @Test
    void decimalCommaAndPointAreEquivalentAtTheBoundary() {
        assertEquals(item("München", 0), ProductInput.parse(0, " München ", "0", "2,5"));
        assertEquals(item("München", 0), ProductInput.parse(0, "München", "0", "2.50"));
        var max = ProductInput.parse(0, "x".repeat(120), "2147483647", "9999999999,99");
        assertEquals(new BigDecimal("21474836469978525163.53"), max.stockValue());
    }

    @Test
    void staleUpdateAndDeleteCannotOverwriteAnotherSession() throws SQLException {
        try (var first = open(); var second = open()) {
            first.add(item("Notebook", 2));
            Product before = first.list().get(0);
            Product current = new Product(before.id(), before.name(), 4, before.price());
            second.update(before, current);
            assertThrows(StaleProductException.class, () -> first.update(before, before));
            assertThrows(StaleProductException.class, () -> first.delete(before));
            assertEquals(current, first.list().get(0));
            first.update(current, current);
        }
    }

    @Test
    void disallowsAccidentallyCopyingOrReassigningIds() throws SQLException {
        try (var store = open()) {
            store.add(item("Pencil", 1));
            var existing = store.list().get(0);
            assertThrows(IllegalArgumentException.class, () -> store.add(existing));
            assertThrows(IllegalArgumentException.class, () -> store.update(existing, item("Pen", 2)));
            assertThrows(IllegalArgumentException.class, () -> store.delete(item("Pen", 2)));
            assertEquals(1, store.list().size());
        }
    }

    @Test
    void filtersUseLiteralNamesAndExactIdsAndPreserveEditTarget() throws Exception {
        try (var store = open()) {
            store.add(item("A4 paper", 5));
            store.add(item("Pen [red]", 0));
            long pen = store.list().get(1).id();
            SwingUtilities.invokeAndWait(() -> {
                InventoryPanel panel = createPanel(store);
                panel.search.setText("PEN [");
                assertEquals(1, panel.table.getRowCount());
                panel.table.setRowSelectionInterval(0, 0);
                assertEquals("Pen [red]", panel.name.getText());
                panel.search.setText("unknown");
                assertFalse(panel.delete.isEnabled());
                assertEquals(0, panel.table.getRowCount());
                panel.search.setText(Long.toString(pen));
                panel.emptyOnly.doClick(0);
                assertEquals("1 of 2", panel.shown.getText());
                panel.table.setRowSelectionInterval(0, 0);
                panel.stock.setText("8");
                panel.save.doClick(0);
                assertEquals("0 of 2", panel.shown.getText());
                assertFalse(panel.delete.isEnabled());
                panel.emptyOnly.doClick(0);
                assertEquals(8, panel.table.getValueAt(0, 2));
            });
            assertEquals(5, store.list().get(0).quantity());
            assertEquals(8, store.list().get(1).quantity());
        }
    }

    @Test
    void staleUiShowsRecoveryAndRefreshReadsSavedValues() throws Exception {
        try (var store = open(); var second = open()) {
            store.add(item("Paper", 1));
            SwingUtilities.invokeAndWait(() -> {
                InventoryPanel panel = createPanel(store);
                panel.table.setRowSelectionInterval(0, 0);
                try {
                    var existing = second.list().get(0);
                    second.update(existing, new Product(existing.id(), "Paper", 12, existing.price()));
                } catch (SQLException failure) {
                    throw new AssertionError(failure);
                }
                panel.stock.setText("4");
                panel.save.doClick(0);
                assertTrue(panel.status.getText().contains("Refresh"));
                panel.refresh.doClick(0);
                assertEquals(12, panel.table.getValueAt(0, 2));
            });
        }
    }

    private static InventoryPanel createPanel(InventoryStore store) {
        try {
            return new InventoryPanel(store, product -> true);
        } catch (SQLException failure) {
            throw new AssertionError(failure);
        }
    }
}
