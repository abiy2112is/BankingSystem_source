package banking.model;

import banking.exception.BankingException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for all account types.
 *
 * Provides shared fields (account number, balance, interest rate, transaction
 * history) and concrete implementations of deposit and transfer.
 * Subclasses must implement {@link #withdraw(double)} and
 * {@link #applyInterest()} to enforce their own rules.
 */
public abstract class Account implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    protected String              accountNumber;  // Unique account identifier
    protected String              accountType;    // Label shown in the UI
    protected double              balance;        // Current balance
    protected double              interestRate;   // Annual interest rate (%)
    protected String              ownerId;        // Customer ID this account belongs to
    protected List<Transaction>   history;        // Complete transaction log

    // Static counter used to generate sequential account numbers
    private static int counter = 1000;

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Base constructor called by every subclass.
     *
     * @param accountType  Label for the account type (e.g. "Savings")
     * @param initialDeposit  Opening deposit (must be > 0)
     * @param interestRate    Annual interest rate as a percentage
     * @param ownerId         Customer ID of the account owner
     * @throws BankingException if initialDeposit is zero or negative
     */
    public Account(String accountType, double initialDeposit,
                   double interestRate, String ownerId) throws BankingException {
        if (initialDeposit <= 0) {
            throw new BankingException("Initial deposit must be greater than zero.",
                    BankingException.INVALID_AMOUNT);
        }
        this.accountNumber = "ACC" + (++counter);
        this.accountType   = accountType;
        this.balance       = initialDeposit;
        this.interestRate  = interestRate;
        this.ownerId       = ownerId;
        this.history       = new ArrayList<>();

        // Record the opening deposit as the first transaction
        history.add(new Transaction(Transaction.Type.DEPOSIT, initialDeposit,
                balance, "Account opened"));
    }

    // ── Concrete shared operations ────────────────────────────────────────────

    /**
     * Deposits money into this account.
     *
     * @param amount  Positive amount to add
     * @throws BankingException if amount is not positive
     */
    public void deposit(double amount) throws BankingException {
        if (amount <= 0) {
            throw new BankingException("Deposit amount must be positive.",
                    BankingException.INVALID_AMOUNT);
        }
        balance += amount;
        history.add(new Transaction(Transaction.Type.DEPOSIT, amount, balance, "Deposit"));
    }

    /**
     * Transfers money from this account to another account.
     * Calls {@link #withdraw(double)} internally so subclass rules are respected.
     *
     * @param target  Destination account
     * @param amount  Amount to transfer
     * @throws BankingException if funds are insufficient or amount is invalid
     */
    public void transfer(Account target, double amount) throws BankingException {
        withdraw(amount);  // This will record a WITHDRAWAL on this account
        // Replace last history entry with a more descriptive TRANSFER_OUT entry
        history.remove(history.size() - 1);
        history.add(new Transaction(Transaction.Type.TRANSFER_OUT, amount, balance,
                "Transfer to " + target.getAccountNumber()));
        // Credit the target account
        target.balance += amount;
        target.history.add(new Transaction(Transaction.Type.TRANSFER_IN, amount,
                target.balance, "Transfer from " + accountNumber));
    }

    // ── Abstract methods subclasses must implement ────────────────────────────

    /**
     * Withdraws money from the account.
     * Each account type enforces its own rules (minimum balance, overdraft, etc.).
     *
     * @param amount  Amount to withdraw
     * @throws BankingException if the withdrawal is not permitted
     */
    public abstract void withdraw(double amount) throws BankingException;

    /**
     * Applies the periodic interest calculation to the balance.
     * Savings accounts add interest; current accounts may charge fees, etc.
     */
    public abstract void applyInterest();

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String            getAccountNumber() { return accountNumber; }
    public String            getAccountType()   { return accountType; }
    public double            getBalance()       { return balance; }
    public double            getInterestRate()  { return interestRate; }
    public String            getOwnerId()       { return ownerId; }
    public List<Transaction> getHistory()       { return Collections.unmodifiableList(history); }

    public void setInterestRate(double rate)    { this.interestRate = rate; }

    /**
     * Human-readable summary of this account — used in combo-boxes and tables.
     */
    @Override
    public String toString() {
        return String.format("%s (%s) — Balance: %.2f ETB", accountNumber, accountType, balance);
    }
}
