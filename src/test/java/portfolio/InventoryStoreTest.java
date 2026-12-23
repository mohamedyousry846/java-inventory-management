package portfolio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventoryStoreTest {
    @TempDir Path temp;

    private InventoryStore open() throws SQLException {
        return new InventoryStore("jdbc:h2:" + temp.resolve("inventory").toAbsolutePath());
    }

    @Test
    void changesSurviveClosingAndReopeningTheDatabase() throws SQLException {
        try (var store = open()) {
            assertTrue(store.list().isEmpty());
            store.add(new Product(0, "Notebook", 12, new BigDecimal("2.50")));
        }

        Product updated;
        try (var store = open()) {
            var notebook = store.list().get(0);
            assertTrue(notebook.id() > 0);
            assertEquals("Notebook", notebook.name());
            assertEquals(new BigDecimal("30.00"), notebook.stockValue());
            updated = new Product(notebook.id(), notebook.name(), 8, notebook.price());
            store.update(notebook, updated);
        }

        try (var store = open()) {
            assertEquals(List.of(updated), store.list());
            assertEquals(new BigDecimal("20.00"), store.list().get(0).stockValue());
            store.delete(updated);
        }
        try (var store = open()) {
            assertTrue(store.list().isEmpty());
        }
    }

    @Test
    void productIdsKeepIdenticallyNamedItemsSeparate() throws SQLException {
        try (var store = open()) {
            var item = new Product(0, "Artist's pencil", 2, new BigDecimal("0.10"));
            store.add(item);
            store.add(item);
            var pair = store.list();
            assertNotEquals(pair.get(0).id(), pair.get(1).id());
            store.delete(pair.get(0));
            assertEquals(List.of(pair.get(1)), store.list());
            assertEquals("Artist's pencil", pair.get(1).name());
        }
    }

    @Test
    void editsToMissingProductsAreReported() throws SQLException {
        try (var store = open()) {
            var missing = new Product(42, "Pen", 1, BigDecimal.ONE);
            assertThrows(SQLException.class, () -> store.update(missing, missing));
            assertThrows(SQLException.class, () -> store.delete(missing));
            assertTrue(store.list().isEmpty());
        }
    }

    @Test
    void validatesDatabaseLimitsAndKeepsDecimalPrecision() {
        assertThrows(IllegalArgumentException.class, () -> new Product(0, " ", 1, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "x".repeat(121), 0, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "Pen", -1, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "Pen", 1, new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "Pen", 1, new BigDecimal("0.001")));
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "Pen", 1, new BigDecimal("10000000000")));
        var valid = new Product(0, "  Pen  ", 3, new BigDecimal("0.10"));
        assertEquals("Pen", valid.name());
        assertEquals(new BigDecimal("0.30"), valid.stockValue());
        assertEquals(new BigDecimal("0.00"), new Product(0, "Pen", 0, BigDecimal.ZERO).stockValue());
    }
}
