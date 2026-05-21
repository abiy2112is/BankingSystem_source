package banking.handler;

import banking.exception.BankingException;
import banking.model.Account;
import banking.model.Customer;
import java.sql.*;

/**
 * Handles all database operations via JDBC.
 *
 * Uses SQLite — no installation required; the database is a single .db file
 * in the project folder. The SQLite JDBC driver (sqlite-jdbc-*.jar) must be
 * on the classpath (see step-by-step setup instructions).
 *
 * Tables created automatically on first run:
 *   CUSTOMERS — customer personal details
 *   ACCOUNTS  — account summary rows (balance updated on each operation)
 */
public class DatabaseHandler {

    /** Path to the SQLite database file */
    private static final String DB_URL = "jdbc:sqlite:bank_records.db";

    private Connection connection;  // Active JDBC connection

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    /**
     * Opens a connection to the SQLite database and creates the required
     * tables if they do not already exist.
     *
     * @throws BankingException if the driver or database cannot be reached
     */
    public void connect() throws BankingException {
        try {
            // Load the SQLite driver
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            connection.setAutoCommit(true);
            createTablesIfAbsent();
        } catch (ClassNotFoundException e) {
            throw new BankingException(
                    "SQLite JDBC driver not found. Add sqlite-jdbc.jar to the classpath.",
                    BankingException.DB_ERROR);
        } catch (SQLException e) {
            throw new BankingException(
                    "Database connection failed: " + e.getMessage(),
                    BankingException.DB_ERROR);
        }
    }

    /**
     * Closes the database connection.
     * Always call this when the application exits.
     */
    public void close() {
        if (connection != null) {
            try { connection.close(); } catch (SQLException ignored) {}
        }
    }

    // ── Schema creation ───────────────────────────────────────────────────────

    /**
     * Creates the CUSTOMERS and ACCOUNTS tables if they do not already exist.
     */
    private void createTablesIfAbsent() throws SQLException {
        String sqlCustomers =
                "CREATE TABLE IF NOT EXISTS CUSTOMERS ("
                + "  customer_id TEXT PRIMARY KEY,"
                + "  name        TEXT NOT NULL,"
                + "  address     TEXT,"
                + "  phone       TEXT,"
                + "  email       TEXT"
                + ");";

        String sqlAccounts =
                "CREATE TABLE IF NOT EXISTS ACCOUNTS ("
                + "  account_number TEXT PRIMARY KEY,"
                + "  account_type   TEXT NOT NULL,"
                + "  balance        REAL NOT NULL,"
                + "  interest_rate  REAL,"
                + "  customer_id    TEXT,"
                + "  FOREIGN KEY (customer_id) REFERENCES CUSTOMERS(customer_id)"
                + ");";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sqlCustomers);
            stmt.execute(sqlAccounts);
        }
    }

    // ── Customer CRUD ─────────────────────────────────────────────────────────

    /**
     * Inserts or replaces a customer record in the database.
     *
     * @param customer  Customer to save
     * @throws BankingException on SQL error
     */
    public void upsertCustomer(Customer customer) throws BankingException {
        String sql = "INSERT OR REPLACE INTO CUSTOMERS "
                   + "(customer_id, name, address, phone, email) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerId());
            ps.setString(2, customer.getName());
            ps.setString(3, customer.getAddress());
            ps.setString(4, customer.getPhone());
            ps.setString(5, customer.getEmail());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BankingException("Failed to save customer: " + e.getMessage(),
                    BankingException.DB_ERROR);
        }
    }

    /**
     * Deletes a customer record by ID.
     *
     * @param customerId  Customer ID to delete
     * @throws BankingException on SQL error
     */
    public void deleteCustomer(String customerId) throws BankingException {
        try (PreparedStatement ps =
                     connection.prepareStatement("DELETE FROM CUSTOMERS WHERE customer_id=?")) {
            ps.setString(1, customerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BankingException("Failed to delete customer: " + e.getMessage(),
                    BankingException.DB_ERROR);
        }
    }

    // ── Account CRUD ──────────────────────────────────────────────────────────

    /**
     * Inserts or replaces an account record.
     *
     * @param account  Account to save
     * @throws BankingException on SQL error
     */
    public void upsertAccount(Account account) throws BankingException {
        String sql = "INSERT OR REPLACE INTO ACCOUNTS "
                   + "(account_number, account_type, balance, interest_rate, customer_id) "
                   + "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, account.getAccountNumber());
            ps.setString(2, account.getAccountType());
            ps.setDouble(3, account.getBalance());
            ps.setDouble(4, account.getInterestRate());
            ps.setString(5, account.getOwnerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BankingException("Failed to save account: " + e.getMessage(),
                    BankingException.DB_ERROR);
        }
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    /**
     * Returns a formatted string listing all customers and their account
     * summaries, for display in the admin panel.
     *
     * @return multi-line text summary, or an error message
     */
    public String getFullSummary() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT c.customer_id, c.name, a.account_number, "
                   + "a.account_type, a.balance "
                   + "FROM CUSTOMERS c "
                   + "LEFT JOIN ACCOUNTS a ON c.customer_id = a.customer_id "
                   + "ORDER BY c.customer_id";
        try (Statement stmt  = connection.createStatement();
             ResultSet rs    = stmt.executeQuery(sql)) {
            while (rs.next()) {
                sb.append(String.format("%-12s %-20s | %-10s %-14s %.2f ETB%n",
                        rs.getString("customer_id"),
                        rs.getString("name"),
                        rs.getString("account_number"),
                        rs.getString("account_type"),
                        rs.getDouble("balance")));
            }
        } catch (SQLException e) {
            sb.append("Database error: ").append(e.getMessage());
        }
        return sb.toString();
    }

    /** Returns true if a live connection exists */
    public boolean isConnected() {
        try { return connection != null && !connection.isClosed(); }
        catch (SQLException e) { return false; }
    }
}
