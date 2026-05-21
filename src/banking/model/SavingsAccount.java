package banking.model;

import banking.exception.BankingException;

/**
 * A savings account.
 *
 * Rules:
 * - Balance may never fall below {@code minBalance}.
 * - Interest is calculated as: balance × (interestRate / 100) and added to balance.
 */
public class SavingsAccount extends Account {

    private static final long serialVersionUID = 1L;

    /** Minimum balance that must remain in the account at all times */
    private double minBalance;

    /**
     * Creates a new SavingsAccount.
     *
     * @param initialDeposit  Opening deposit (must be ≥ minBalance)
     * @param interestRate    Annual interest rate (%)
     * @param ownerId         ID of the owning customer
     * @param minBalance      Minimum allowed balance
     * @throws BankingException if initial deposit is insufficient
     */
    public SavingsAccount(double initialDeposit, double interestRate,
                          String ownerId, double minBalance) throws BankingException {
        super("Savings", initialDeposit, interestRate, ownerId);
        if (initialDeposit < minBalance) {
            throw new BankingException(
                    "Initial deposit must be at least the minimum balance: " + minBalance,
                    BankingException.INVALID_AMOUNT);
        }
        this.minBalance = minBalance;
    }

    /**
     * Withdraws money, ensuring the minimum balance is maintained.
     *
     * @param amount  Amount to withdraw
     * @throws BankingException if withdrawal would breach the minimum balance
     */
    @Override
    public void withdraw(double amount) throws BankingException {
        if (amount <= 0) {
            throw new BankingException("Withdrawal amount must be positive.",
                    BankingException.INVALID_AMOUNT);
        }
        if ((balance - amount) < minBalance) {
            throw new BankingException(
                    String.format("Insufficient funds. Minimum balance of %.2f must be maintained.", minBalance),
                    BankingException.INSUFFICIENT_FUNDS);
        }
        balance -= amount;
        history.add(new Transaction(Transaction.Type.WITHDRAWAL, amount, balance, "Withdrawal"));
    }

    /**
     * Adds simple annual interest to the balance.
     * Call this method once per interest period (e.g. monthly or annually).
     */
    @Override
    public void applyInterest() {
        double interest = balance * (interestRate / 100.0);
        balance += interest;
        history.add(new Transaction(Transaction.Type.INTEREST, interest, balance,
                String.format("Interest applied at %.2f%%", interestRate)));
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public double getMinBalance()             { return minBalance; }
    public void   setMinBalance(double min)   { this.minBalance = min; }
}
