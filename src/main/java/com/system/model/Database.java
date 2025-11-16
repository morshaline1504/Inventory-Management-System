package com.system.model;

import com.system.model.OrderDataCollector.CollectedOrderItem;

import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Timer;
import java.util.TimerTask;

import javafx.application.Platform;

public class Database {

    private static volatile Database instance;
    private Connection conn;
    private static final DateTimeFormatter BACKUP_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final ExecutorService backupExecutor = Executors.newSingleThreadExecutor();
    private Timer backupTimer;

    private Database() {
        try {
            System.out.println("Loading DB...");
            conn = DriverManager.getConnection("jdbc:sqlite:shopkeeper.db");
            initializeSchema();
            seedDefaultUsers();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static Database getInstance() {
        if (instance == null) {
            synchronized (Database.class) {
                if (instance == null) instance = new Database();
            }
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        if (conn == null || conn.isClosed()) {
            conn = DriverManager.getConnection("jdbc:sqlite:shopkeeper.db");
        }
        return conn;
    }

    private void initializeSchema() throws SQLException {
        if (conn == null) throw new IllegalStateException("No database connection");
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL,
                    role TEXT CHECK(role IN ('owner', 'employee')) NOT NULL
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS employees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    phone TEXT,
                    address TEXT,
                    status TEXT CHECK(status IN ('hired', 'removed')) DEFAULT 'hired'
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS products (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    description TEXT,
                    price REAL NOT NULL,
                    stock INTEGER NOT NULL
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS customers (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    phone TEXT,
                    email TEXT
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS orders (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    customer_id INTEGER,
                    order_date TEXT DEFAULT CURRENT_TIMESTAMP,
                    is_draft INTEGER DEFAULT 0,
                    FOREIGN KEY (customer_id) REFERENCES customers(id)
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS order_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    order_id INTEGER,
                    product_id INTEGER,
                    quantity INTEGER,
                    price REAL,
                    total REAL GENERATED ALWAYS AS (price * quantity) VIRTUAL,
                    FOREIGN KEY (order_id) REFERENCES orders(id),
                    FOREIGN KEY (product_id) REFERENCES products(id)
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS order_backup (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    order_id INTEGER,
                    customer_id INTEGER,
                    customer_name TEXT,
                    product_name TEXT,
                    order_date TEXT,
                    total_amount REAL,
                    backup_time TEXT DEFAULT CURRENT_TIMESTAMP
                )
            """);

            // Indexes
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_order_items_product_id ON order_items(product_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON orders(customer_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_orders_is_draft ON orders(is_draft)");
        }
    }

    private void seedDefaultUsers() {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO users (username, password, role) VALUES (?, ?, ?)")) {
            ps.setString(1, "owner1");
            ps.setString(2, "pass123");
            ps.setString(3, "owner");
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public String authenticateUser(String username, String password, String loginType) {
        String role = null;
        try {
            if ("owner".equalsIgnoreCase(loginType)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT role FROM users WHERE username = ? AND password = ?")) {
                    ps.setString(1, username);
                    ps.setString(2, password);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) role = rs.getString("role");
                }
            } else if ("employee".equalsIgnoreCase(loginType)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM employees WHERE name = ? AND phone = ? AND status = 'hired'")) {
                    ps.setString(1, username);
                    ps.setString(2, password);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) role = "employee";
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return role;
    }

    public interface BackupCommand {
        void execute() throws IOException; }

    public class SqliteBackupCommand implements BackupCommand {
        private final String sourceDbFile = "shopkeeper.db";
        private final String backupDir = "backup/";

        @Override
        public void execute() throws IOException {
            Files.createDirectories(Paths.get(backupDir));
            String timestamp = LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT);
            String backupFileName = backupDir + "backup_" + timestamp + ".db";
            Path sourcePath = Paths.get(sourceDbFile);
            Path targetPath = Paths.get(backupFileName);
            Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Database backup created at: " + backupFileName);
        }
    }

    public class BackupInvoker {
        private final BackupCommand command;
        public BackupInvoker(BackupCommand command) { this.command = command; }
        public void backup() {
            try { command.execute(); }
            catch (IOException e) { e.printStackTrace(); }
        }
    }

    public void performBackup() {
        backupExecutor.submit(() -> {
            BackupCommand backupCommand = new SqliteBackupCommand();
            BackupInvoker invoker = new BackupInvoker(backupCommand);
            invoker.backup();
            saveCollectedOrderData();
        });
    }

    private void saveCollectedOrderData() {
        try {
            List<CollectedOrderItem> data = OrderDataCollector.getInstance().getCollectedData();
            if (data.isEmpty()) { System.out.println("No collected order data to backup."); return; }

            String backupDir = "backup/";
            Files.createDirectories(Paths.get(backupDir));
            String timestamp = LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT);
            Path filePath = Paths.get(backupDir + "orders_backup_" + timestamp + ".csv");

            StringBuilder sb = new StringBuilder();
            sb.append("CustomerID,CustomerName,ProductID,ProductName,Quantity,Price,OrderDate\n");
            for (CollectedOrderItem item : data) {
                sb.append(item.customerId).append(",")
                        .append(item.customerName).append(",")
                        .append(item.productId).append(",")
                        .append(item.productName).append(",")
                        .append(item.quantity).append(",")
                        .append(item.price).append(",")
                        .append(item.orderDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                        .append("\n");
            }

            Files.write(filePath, sb.toString().getBytes());
            System.out.println("Order data backup saved: " + filePath);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public Path getLatestOrderBackupFile() throws IOException {
        Path backupDir = Paths.get("backup/");
        if (!Files.exists(backupDir)) return null;
        return Files.list(backupDir)
                .filter(f -> f.getFileName().toString().startsWith("orders_backup_"))
                .max(Comparator.comparingLong(f -> f.toFile().lastModified()))
                .orElse(null);
    }

    public void startAutoBackupPrompt(Runnable promptTask, long intervalMillis) {
        stopAutoBackupPrompt();
        backupTimer = new Timer(true);
        backupTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() { Platform.runLater(promptTask); }
        }, intervalMillis, intervalMillis);
    }

    public void stopAutoBackupPrompt() {
        if (backupTimer != null) {
            backupTimer.cancel();
            backupTimer = null;
        }
    }

    public void backupOrders(String timeRange) {
        String sql = """
            INSERT INTO order_backup (order_id, customer_id, customer_name, product_name, order_date, total_amount)
            SELECT o.id, c.id, c.name, p.name, o.order_date, (oi.price * oi.quantity)
            FROM orders o
            JOIN customers c ON o.customer_id = c.id
            JOIN order_items oi ON o.id = oi.order_id
            JOIN products p ON oi.product_id = p.id
            WHERE o.order_date >= datetime('now', ?)
        """;
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, "-" + timeRange); // e.g., "2 hours", "10 days"
            stmt.executeUpdate();
            System.out.println(" Backup completed for last " + timeRange);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<String> getBackupData(String timeRange) {
        try {
            String sqliteInterval = parseTimeRangeToSQLiteInterval(timeRange);
            String sql = """
                SELECT order_id, customer_id, customer_name, product_name, order_date, total_amount
                FROM order_backup
                WHERE backup_time >= datetime('now', ?)
                ORDER BY order_date DESC
            """;
            try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
                stmt.setString(1, sqliteInterval);
                ResultSet rs = stmt.executeQuery();
                List<String> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(String.format(
                            "OrderID: %d | Customer: %s | Product: %s | Date: %s | Total: %.2f",
                            rs.getInt("order_id"),
                            rs.getString("customer_name"),
                            rs.getString("product_name"),
                            rs.getString("order_date"),
                            rs.getDouble("total_amount")
                    ));
                }
                return rows;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private String parseTimeRangeToSQLiteInterval(String input) {
        input = input.trim().toLowerCase();
        if (input.endsWith("h") || input.endsWith("hour") || input.endsWith("hours")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " hours";
        } else if (input.endsWith("m") || input.endsWith("min") || input.endsWith("minutes")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " minutes";
        } else if (input.endsWith("d") || input.endsWith("day") || input.endsWith("days")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " days";
        } else {
            return "-24 hours";
        }
    }
}
