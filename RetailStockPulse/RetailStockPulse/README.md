# Retail Stock Pulse

## Run in Eclipse with Java 26

1. Import the `RetailStockPulse` folder as an **Existing Maven Project**.
2. In **Window > Preferences > Java > Installed JREs**, add and select JDK 26.
3. In the project, choose **Maven > Update Project**, then **Run As > Java Application** on `app.Main`.

The project targets Java 26. Eclipse resolves H2 and MySQL Connector/J through Maven. The default connection is a local, persistent H2 database; it creates its tables and starter categories on first run. The data files are stored under `data/` in the project.

To use MySQL instead, create the schema by running `database/schema-mysql.sql`, then set `DB_URL`, `DB_USER`, and `DB_PASSWORD` in the Eclipse launch configuration. For example, `DB_URL` can be `jdbc:mysql://localhost:3306/retail_stock_pulse?serverTimezone=UTC`.

From the main menu, choose **Export inventory to CSV** to save a current snapshot of every product, including its SKU, name, category, selling price, current stock, and reorder level. Enter a file path when prompted, or press Enter to create a timestamped CSV in the application's working directory.
