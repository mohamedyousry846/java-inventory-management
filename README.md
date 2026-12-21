# Java Inventory Management

[![Java build and tests](https://github.com/mohamedyousry846/java-inventory-management/actions/workflows/build.yml/badge.svg)](https://github.com/mohamedyousry846/java-inventory-management/actions/workflows/build.yml)

A desktop app for recording stock, updating prices and checking inventory value. Each product has a stable ID, so two products can share a name and still be edited independently.

This is a **portfolio reconstruction** of a 2024 university team project. My role on the original team included connecting the interface to the database and helping test the application. This edition uses Java Swing with FlatLaf, JDBC and an embedded H2 database.

![The inventory editor with a sample notebook selected. Eight notebooks at €2.50 each have a stock value of €20.00.](inventory.png)

## Run locally

Use a desktop with JDK 17 or 21 and Maven 3.9. Run these commands from the repository root.

```bash
mvn clean verify
java -jar target/java-inventory-management-1.0.0.jar
```

Maven bundles the runtime dependencies into the JAR. The app starts with an empty inventory and creates `data/inventory.mv.db` in the directory where you launch it. Reopen it from that directory to use the same inventory.

## Try a stock adjustment

| Action | Expected result |
| --- | --- |
| Enter `Notebook`, `12` units and a unit price of `2.50`. Click **Add product**. | The table shows a stock value of €30.00. |
| Select the row, change the stock to `8` and click **Save changes**. | The same product now has a value of €20.00. |
| Close and reopen the app. | The notebook still has 8 units in stock. |
| Select the notebook, click **Delete** and confirm. | The row disappears and the totals update. |

The editor accepts a decimal point or comma. Stock must be a nonnegative whole number. Prices can have up to two decimal places.

## How a change reaches the database

```mermaid
flowchart TD
    Form["Swing product editor"] --> Product["Product validation"]
    Product --> Store["InventoryStore"]
    Store -->|Prepared statements| DB[("H2 file")]
    DB -->|Saved rows| Table["Sortable inventory table"]
    Table -->|Selected ID| Form
```

- [InventoryPanel](src/main/java/portfolio/InventoryPanel.java) converts the selected table row to its model index so sorting preserves the edit target.
- [Product](src/main/java/portfolio/Product.java) uses `BigDecimal` for prices and multiplies the unit price by the quantity to calculate stock value.
- [InventoryStore](src/main/java/portfolio/InventoryStore.java) creates the `products` table and uses parameterized SQL for writes. H2 generates the primary key and enforces nonnegative quantities and prices.

## Verification

Run `mvn test` to exercise the [database](src/test/java/portfolio/InventoryStoreTest.java) and [Swing controls](src/test/java/portfolio/InventoryPanelTest.java) with temporary databases. The tests cover reopening the database, duplicate names, missing rows, invalid values, sorted selections and delete confirmation.

[GitHub Actions](https://github.com/mohamedyousry846/java-inventory-management/actions/workflows/build.yml) also launches the packaged JAR on a virtual display and checks that the main window opens and H2 creates its database. To try the app without Maven, sign in to GitHub, download `inventory-desktop` from a successful run, unzip it and run `java -jar java-inventory-management-1.0.0.jar` from the extracted folder.
