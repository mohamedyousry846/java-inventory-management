package portfolio;

import java.math.BigDecimal;

public record Product(long id, String name, int quantity, BigDecimal price) {
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

    public Product {
        if (id < 0) {
            throw new IllegalArgumentException("The product ID cannot be negative.");
        }
        if (name == null || name.isBlank() || name.strip().length() > 120) {
            throw new IllegalArgumentException("Enter a product name of 1 to 120 characters.");
        }
        name = name.strip();
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Use a single line for the product name.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Stock must be zero or more.");
        }
        if (price == null || price.signum() < 0 || price.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Enter a price between 0 and 9999999999.99.");
        }
        if (price.scale() > 2) {
            throw new IllegalArgumentException("Use at most two decimal places.");
        }
        price = price.setScale(2);
    }

    public BigDecimal stockValue() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
