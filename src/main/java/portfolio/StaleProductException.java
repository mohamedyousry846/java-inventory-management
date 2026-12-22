package portfolio;

import java.sql.SQLException;

/** The originally displayed values no longer identify the current database row. */
final class StaleProductException extends SQLException {
    StaleProductException() {
        super("Another edit changed or removed this item. Refresh before trying again.");
    }
}
