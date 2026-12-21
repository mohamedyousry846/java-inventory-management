package portfolio;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

final class InventoryPanel extends JPanel {
    private static final Color INK = new Color(0x162E38);
    private static final Color ACCENT = new Color(0x006A60);
    private static final Color MUTED = new Color(0x536874);
    private static final Color ERROR = new Color(0xAB3243);

    private final InventoryStore store;
    private final Predicate<Product> confirmDelete;
    private final ProductTableModel rows = new ProductTableModel();
    private final JLabel summary = new JLabel();
    private final JLabel formTitle = new JLabel();
    private final JLabel status = new JLabel(" ");

    final JTable table = new JTable(rows);
    final JTextField name = new JTextField();
    final JTextField stock = new JTextField();
    final JTextField price = new JTextField();
    final JButton save = new JButton();
    final JButton reset = new JButton();
    final JButton delete = new JButton("Delete");
    final JButton refresh = new JButton("Refresh");

    InventoryPanel(InventoryStore store, Predicate<Product> confirmDelete) throws SQLException {
        super(new BorderLayout(18, 18));
        this.store = store;
        this.confirmDelete = confirmDelete;
        setBackground(new Color(0xF2F6F6));
        setBorder(new EmptyBorder(24, 26, 18, 26));
        setPreferredSize(new Dimension(980, 550));
        add(header(), BorderLayout.NORTH);
        add(productTable(), BorderLayout.CENTER);
        add(editor(), BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelection();
            }
        });
        save.addActionListener(event -> saveProduct());
        reset.addActionListener(event -> clearEditor());
        delete.addActionListener(event -> deleteProduct());
        refresh.addActionListener(event -> refreshList(""));
        loadProducts();
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout(18, 5));
        header.setOpaque(false);
        JLabel heading = new JLabel("Product inventory");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 26f));
        heading.setForeground(INK);
        summary.setForeground(MUTED);
        header.add(heading, BorderLayout.CENTER);
        header.add(summary, BorderLayout.SOUTH);
        header.add(refresh, BorderLayout.EAST);
        return header;
    }

    private JScrollPane productTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(44);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xD6F1EA));
        table.setSelectionForeground(INK);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xE2EAEA));
        table.setForeground(INK);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        table.getTableHeader().setBackground(new Color(0xE4EDED));
        table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD, 13f));
        int[] widths = {60, 236, 84, 105, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        var centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Long.class, centered);
        table.setDefaultRenderer(Integer.class, centered);
        var currency = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setText(money((BigDecimal) value));
            }
        };
        currency.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(BigDecimal.class, currency);
        return new JScrollPane(table);
    }

    private JPanel editor() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 20, 20, 20));
        form.setPreferredSize(new Dimension(278, 400));
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 19f));
        formTitle.setForeground(INK);
        formTitle.setAlignmentX(LEFT_ALIGNMENT);
        form.add(formTitle);
        addField(form, "Product name", name);
        addField(form, "Units in stock", stock);
        addField(form, "Unit price (€)", price);
        form.add(Box.createVerticalStrut(18));
        save.setAlignmentX(LEFT_ALIGNMENT);
        save.setBackground(ACCENT);
        save.setForeground(Color.WHITE);
        save.setFont(save.getFont().deriveFont(Font.BOLD));
        save.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        form.add(save);
        form.add(Box.createVerticalStrut(10));
        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        delete.setForeground(ERROR);
        actions.add(reset);
        actions.add(delete);
        form.add(actions);
        return form;
    }

    private static void addField(JPanel form, String labelText, JTextField input) {
        JLabel label = new JLabel(labelText);
        label.setLabelFor(input);
        label.setForeground(MUTED);
        label.setAlignmentX(LEFT_ALIGNMENT);
        input.setAlignmentX(LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(Box.createVerticalStrut(14));
        form.add(label);
        form.add(Box.createVerticalStrut(4));
        form.add(input);
    }

    private static String money(BigDecimal amount) {
        return String.format(Locale.ROOT, "€%,.2f", amount);
    }

    private void loadProducts() throws SQLException {
        List<Product> products = store.list();
        table.clearSelection();
        rows.setProducts(products);
        long units = products.stream().mapToLong(Product::quantity).sum();
        BigDecimal value = products.stream().map(Product::stockValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        summary.setText(products.size() + (products.size() == 1 ? " product" : " products")
                + "    ·    " + units + (units == 1 ? " unit" : " units")
                + "    ·    " + money(value) + " in stock");
        showSelection();
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        return row < 0 ? null : rows.productAt(table.convertRowIndexToModel(row));
    }

    private void showSelection() {
        Product selected = selectedProduct();
        boolean editing = selected != null;
        formTitle.setText(editing ? "Edit product" : "New product");
        name.setText(editing ? selected.name() : "");
        stock.setText(editing ? Integer.toString(selected.quantity()) : "");
        price.setText(editing ? selected.price().toPlainString() : "");
        save.setText(editing ? "Save changes" : "Add product");
        reset.setText(editing ? "Cancel" : "Clear");
        delete.setEnabled(editing);
        message(rows.getRowCount() == 0 ? "Add your first product using the form." : " ", MUTED);
    }

    private void clearEditor() {
        table.clearSelection();
        showSelection();
        name.requestFocusInWindow();
    }

    private void saveProduct() {
        Product selected = selectedProduct();
        try {
            int quantity = Integer.parseInt(stock.getText().strip());
            String amount = price.getText().strip().replace(',', '.');
            if (!amount.matches("[0-9]+([.][0-9]{1,2})?")) {
                throw new IllegalArgumentException("Enter a nonnegative price, for example 2.50.");
            }
            Product product = new Product(selected == null ? 0 : selected.id(),
                    name.getText(), quantity, new BigDecimal(amount));
            if (selected == null) {
                store.add(product);
            } else {
                store.update(product);
            }
            refreshList(selected == null ? "Product added." : "Changes saved.");
        } catch (NumberFormatException invalidQuantity) {
            message("Enter a whole number for stock, from 0 to 2147483647.", ERROR);
        } catch (IllegalArgumentException invalidProduct) {
            message(invalidProduct.getMessage(), ERROR);
        } catch (SQLException failure) {
            message("Could not save product. " + failure.getMessage(), ERROR);
        }
    }

    private void deleteProduct() {
        Product selected = selectedProduct();
        if (selected == null || !confirmDelete.test(selected)) {
            return;
        }
        try {
            store.delete(selected.id());
            refreshList("Product deleted.");
        } catch (SQLException failure) {
            message("Could not delete product. " + failure.getMessage(), ERROR);
        }
    }

    private void refreshList(String feedback) {
        try {
            loadProducts();
            message(feedback.isEmpty() ? "List refreshed." : feedback, ACCENT);
        } catch (SQLException failure) {
            clearEditor();
            message((feedback + " Could not reload the table. Click Refresh to try again.").strip(), ERROR);
        }
    }

    private void message(String feedback, Color color) {
        status.setText(feedback);
        status.setForeground(color);
    }

    private static final class ProductTableModel extends AbstractTableModel {
        private final String[] headers = {"ID", "Product", "Stock", "Unit price", "Value"};
        private final Class<?>[] types = {Long.class, String.class, Integer.class, BigDecimal.class, BigDecimal.class};
        private List<Product> products = List.of();

        void setProducts(List<Product> products) {
            this.products = products;
            fireTableDataChanged();
        }

        Product productAt(int row) {
            return products.get(row);
        }

        @Override public int getRowCount() { return products.size(); }
        @Override public int getColumnCount() { return headers.length; }
        @Override public String getColumnName(int column) { return headers[column]; }
        @Override public Class<?> getColumnClass(int column) { return types[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            Product product = productAt(row);
            return switch (column) {
                case 0 -> product.id();
                case 1 -> product.name();
                case 2 -> product.quantity();
                case 3 -> product.price();
                case 4 -> product.stockValue();
                default -> throw new IndexOutOfBoundsException(column);
            };
        }
    }
}
