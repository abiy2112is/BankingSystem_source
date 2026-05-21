package banking.model;

import banking.exception.BankingException;

import java.time.LocalDate;

/**
 * A fixed-deposit account.
 *
 * Rules:
 * - The full deposit is locked until the maturity date.
 * - Withdrawals before maturity incur a penalty (10 % of withdrawn amount).
 * - Interest is compounded and credited on maturity (via {@link #applyInterest()}).
 */
public class FixedDepositAccount extends Account {

    private static final long serialVersionUID = 1L;

    /** Percentage of withdrawn amount charged as penalty for early withdrawal */
    private static final double EARLY_WITHDRAWAL_PENALTY = 0.10;

    private final LocalDate maturityDate;   // Date when the deposit matures
    private final int       tenureMonths;   // How long the deposit runs

    /**
     * Creates a new FixedDepositAccount.
     *
     * @param depositAmount  Amount to lock in (becomes the initial balance)
     * @param interestRate   Annual interest rate (%)
     * @param ownerId        ID of the owning customer
     * @param tenureMonths   Duration of the fixed deposit in months
     * @throws BankingException if the deposit amount is invalid
     */
    public FixedDepositAccount(double depositAmount, double interestRate,
                               String ownerId, int tenureMonths) throws BankingException {
        super("Fixed Deposit", depositAmount, interestRate, ownerId);
        this.tenureMonths = tenureMonths;
        this.maturityDate = LocalDate.now().plusMonths(tenureMonths);
    }

    /**
     * Withdraws from the fixed deposit.
     * If before maturity, a 10 % penalty is deducted from the withdrawn amount.
     *
     * @param amount  Amount to withdraw
     * @throws BankingException if insufficient funds after penalty
     */
    @Override
    public void withdraw(double amount) throws BankingException {
        if (amount <= 0) {
            throw new BankingException("Withdrawal amount must be positive.",
                    BankingException.INVALID_AMOUNT);
        }
        boolean isMature = !LocalDate.now().isBefore(maturityDate);
        double  effective = amount;

        if (!isMature) {
            double penalty = amount * EARLY_WITHDRAWAL_PENALTY;
            effective = amount + penalty;   // customer pays amount + penalty
            if (effective > balance) {
                throw new BankingException(
                        "Insufficient funds (including 10% early withdrawal penalty).",
                        BankingException.INSUFFICIENT_FUNDS);
            }
            balance -= effective;
            history.add(new Transaction(Transaction.Type.WITHDRAWAL, effective, balance,
                    String.format("Early withdrawal (penalty %.2f ETB applied)", penalty)));
        } else {
            if (amount > balance) {
                throw new BankingException("Insufficient funds.",
                        BankingException.INSUFFICIENT_FUNDS);
            }
            balance -= amount;
            history.add(new Transaction(Transaction.Type.WITHDRAWAL, amount, balance,
                    "Withdrawal after maturity"));
        }
    }

    /**
     * Credits compound interest for the full tenure and marks the deposit as matured.
     * Formula: A = P × (1 + r/100)^(n/12)
     */
    @Override
    public void applyInterest() {
        double maturityAmount = balance * Math.pow(1 + interestRate / 100.0, tenureMonths / 12.0);
        double interest       = maturityAmount - balance;
        balance               = maturityAmount;
        history.add(new Transaction(Transaction.Type.INTEREST, interest, balance,
                String.format("Maturity interest at %.2f%% for %d months",
                        interestRate, tenureMonths)));
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public LocalDate getMaturityDate()  { return maturityDate; }
    public int       getTenureMonths()  { return tenureMonths; }
    public boolean   isMature()         { return !LocalDate.now().isBefore(maturityDate); }
}
