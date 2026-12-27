# Java Inventory Management

In this Java Swing inventory app, two products can have the same name. Sorting or filtering can also move a product to a different row. The editor uses the product ID to find it and checks the original values before saving a change to H2.

![Inventory editor with eight sample products and a notebook selected](inventory.png)

## Run on your computer

Use a desktop with JDK 17 or 21 and Maven 3.9. From the extracted repository root, run these commands in a terminal.

```bash
mvn clean verify
java -jar target/java-inventory-management-1.0.0.jar
```

Maven bundles the runtime dependencies. The inventory starts empty. H2 creates `data/inventory.mv.db` in the launch directory. Start the app from the same directory each time. If the file is locked, close the other instance and try again.

To run without Maven, sign in to GitHub and download the **inventory-desktop** artifact from a [successful build of the revision you want](https://github.com/mohamedyousry846/java-inventory-management/actions/workflows/build.yml). Unzip it and run `java -jar java-inventory-management-1.0.0.jar` from that folder.

## Try a restock

| Action | Expected result |
|---|---|
| Add a USB-C cable with zero units and a unit price of `9,90`. | The cable has a stable ID and a value of €0.00. |
| Search for `usb`, then enable **Out of stock**. | The cable appears among matching empty products. The header still totals all products. |
| Select the cable, enter 3 units and click **Save changes**. | The cable leaves the filtered view. Clear the filter to see its value of €29.70. |
| Close and reopen the app, then search for the ID. | The quantity is still 3. Delete requires confirmation. |

![A USB search filtered to two products with zero units](inventory-filter.png)

The filter hides the restocked cable because its quantity is now positive. The header includes its €29.70 even when the row is hidden.

## How an edit works

```mermaid
flowchart TD
    View["Sorted and filtered table"] --> Form["Editor with original row"]
    Form --> Validate["Parse and validate values"]
    Validate --> Write["JDBC conditional write"]
    Write --> Match{"Original values still match?"}
    Match -->|Yes| Refresh["Read saved H2 rows"]
    Match -->|No| Conflict["Show conflict and ask for refresh"]
    Refresh --> View
    Conflict --> View
```

- [InventoryPanel](src/main/java/portfolio/InventoryPanel.java) converts visible row positions to model positions. Search matches a case-insensitive name fragment or an exact ID.
- [ProductInput](src/main/java/portfolio/ProductInput.java) parses a whole-number quantity and a decimal price with a comma or point. [Product](src/main/java/portfolio/Product.java) enforces bounds and uses `BigDecimal` for amounts.
- [InventoryStore](src/main/java/portfolio/InventoryStore.java) uses prepared statements. An update or delete checks the row ID and all originally displayed values in one statement. If the stored values differ, refresh and review the current row before reapplying your change.
- [InventoryApp](src/main/java/portfolio/InventoryApp.java) configures FlatLaf, starts Swing on its event thread and closes the JDBC session on exit.

## Verification

Run `mvn test` for the [11 JUnit tests](src/test/java/portfolio). They cover persistence across restarts, duplicate names, invalid input, exact arithmetic, stale writes from two connections, sorting, filtering and delete confirmation. The [workflow](.github/workflows/build.yml) also checks desktop startup on Java 17 and 21.

The screenshots use the real Swing panel and an in-memory sample database. To regenerate them on Linux or macOS after `mvn clean verify`, run the command below from the repository root. On Windows replace the classpath colon with a semicolon.

```bash
java -Djava.awt.headless=true -cp target/test-classes:target/java-inventory-management-1.0.0.jar portfolio.CaptureInventory
```

## Contribution and limits

I helped connect the interface to the database and test the original 2024 university team project. This is a portfolio reconstruction. The current Swing, FlatLaf and H2 implementation, filter controls, conflict checks and automated tests belong to this edition.

The database is local, with no user authentication or encryption configured. Use sample data on a trusted device. The table loads all rows and runs short queries on the UI thread. A larger inventory would need background reads, paging and a movement history.

The conflict check compares values. If a second connection changes a quantity from 3 to 5 and back to 3 before the first saves, the original values match again. Detecting that sequence would require a change history or a version counter.
