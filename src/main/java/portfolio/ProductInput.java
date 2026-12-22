package portfolio;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Parse the editor's two accepted decimal separators without using floating point. */
final class ProductInput {
    private static final Pattern QUANTITY = Pattern.compile("[0-9]+");
    private static final Pattern PRICE = Pattern.compile("[0-9]+([.,][0-9]{1,2})?");

    private ProductInput() {}

    static Product parse(long id, String name, String stock, String price) {
        String units = stock.strip();
        String amount = price.strip();
        if (!QUANTITY.matcher(units).matches()) {
            throw new IllegalArgumentException("Enter a nonnegative whole number for stock.");
        }
        int count;
        try {
            count = Integer.parseInt(units);
        } catch (NumberFormatException overflow) {
            throw new IllegalArgumentException("Stock cannot exceed 2147483647 units.", overflow);
        }
        if (!PRICE.matcher(amount).matches()) {
            throw new IllegalArgumentException("Enter a unit price such as 2.50 or 2,50.");
        }
        return new Product(id, name, count, new BigDecimal(amount.replace(',', '.')));
    }
}
