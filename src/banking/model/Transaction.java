package banking.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Represents a single financial transaction on an account.
 * Immutable once created — all fields are set in the constructor.
 */
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Possible transaction categories */
    public enum Type {
        DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT, INTEREST, LOAN_DISBURSED, LOAN_REPAYMENT
    }

    private final String        transactionId;  // Unique ID
    private final Type          type;           // Category of transaction
    private final double        amount;         // Amount involved
    private final double        balanceAfter;   // Account balance after this transaction
    private final LocalDateTime timestamp;      // When it happened
    private final String        description;    // Free-text note

    /**
     * Creates a new Transaction and auto-generates a unique ID and timestamp.
     *
     * @param type          Type of transaction
     * @param amount        Monetary amount
     * @param balanceAfter  Account balance immediately after this transaction
     * @param description   Short description or note
     */
    public Transaction(Type type, double amount, double balanceAfter, String description) {
        this.transactionId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.type          = type;
        this.amount        = amount;
        this.balanceAfter  = balanceAfter;
        this.timestamp     = LocalDateTime.now();
        this.description   = description;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String        getTransactionId() { return transactionId; }
    public Type          getType()          { return type; }
    public double        getAmount()        { return amount; }
    public double        getBalanceAfter()  { return balanceAfter; }
    public LocalDateTime getTimestamp()     { return timestamp; }
    public String        getDescription()  { return description; }

    /**
     * Returns a formatted string suitable for display in a table row.
     */
    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
        return String.format("[%s] %s | %s | Amount: %.2f | Balance: %.2f",
                transactionId, timestamp.format(fmt), type, amount, balanceAfter);
    }
}
