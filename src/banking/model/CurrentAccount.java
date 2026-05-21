package banking.model;

import banking.exception.BankingException;

/**
 * A current (checking) account that supports overdraft.
 *
 * Rules:
 * - The balance may go negative, but not beyond {@code -overdraftLimit}.
 * - No interest is earned; instead, a small overdraft fee is charged when the
 *   balance is negative at the time {@link #applyInterest()} is called.
 */
public class CurrentAccount extends Account {

    private static final long serialVersionUID = 1L;

    /** Maximum amount the account may be overdrawn */
    private double overdraftLimit;

    /** Monthly fee charged when balance is negative */
    private static final double OVERDRAFT_FEE = 50.0;

    /**
     * Creates a new CurrentAccount.
     *
     * @param initialDeposit  Opening deposit
     * @param ownerId         ID of the owning customer
     * @param overdraftLimit  Maximum allowed overdraft (positive value)
     * @throws BankingException if the initial deposit is invalid
     */
    public CurrentAccount(double initialDeposit, String ownerId,
                          double overdraftLimit) throws BankingException {
        super("Current", initialDeposit, 0.0, ownerId);
        this.overdraftLimit = overdraftLimit;
    }

    /**
     * Withdraws money, allowing overdraft up to the overdraft limit.
     *
     * @param amount  Amount to withdraw
     * @throws BankingException if the overdraft limit would be exceeded
     */
    @Override
    public void withdraw(double amount) throws BankingException {
        if (amount <= 0) {
            throw new BankingException("Withdrawal amount must be positive.",
                    BankingException.INVALID_AMOUNT);
        }
        if ((balance - amount) < -overdraftLimit) {
            throw new BankingException(
                    String.format("Overdraft limit of %.2f exceeded.", overdraftLimit),
                    BankingException.OVERDRAFT_EXCEEDED);
        }
        balance -= amount;
        history.add(new Transaction(Transaction.Type.WITHDRAWAL, amount, balance, "Withdrawal"));
    }

    /**
     * Charges an overdraft fee if the account is currently overdrawn.
     */
    @Override
    public void applyInterest() {
        if (balance < 0) {
            balance -= OVERDRAFT_FEE;
            history.add(new Transaction(Transaction.Type.WITHDRAWAL, OVERDRAFT_FEE,
                    balance, "Overdraft fee"));
        }
    }

    /** Returns true when the account is currently overdrawn */
    public boolean isOverdrawn() { return balance < 0; }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public double getOverdraftLimit()              { return overdraftLimit; }
    public void   setOverdraftLimit(double limit)  { this.overdraftLimit = limit; }
}
