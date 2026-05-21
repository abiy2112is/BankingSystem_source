package banking.exception;

/**
 * Custom exception class for banking operations.
 * Thrown whenever an invalid or illegal banking action occurs.
 */
public class BankingException extends Exception {

    /** Numeric code identifying the type of error */
    private final int errorCode;

    /**
     * Constructs a BankingException with a message and error code.
     *
     * @param message   Human-readable description of the error
     * @param errorCode Numeric code for the error category
     */
    public BankingException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Constructs a BankingException with a message only (code defaults to 0).
     *
     * @param message Human-readable description of the error
     */
    public BankingException(String message) {
        super(message);
        this.errorCode = 0;
    }

    /**
     * Returns the error code associated with this exception.
     *
     * @return integer error code
     */
    public int getErrorCode() {
        return errorCode;
    }

    // ── Common error code constants ───────────────────────────────────────────
    public static final int INSUFFICIENT_FUNDS    = 1001;
    public static final int INVALID_AMOUNT        = 1002;
    public static final int ACCOUNT_NOT_FOUND     = 1003;
    public static final int CUSTOMER_NOT_FOUND    = 1004;
    public static final int DUPLICATE_ACCOUNT     = 1005;
    public static final int PREMATURE_WITHDRAWAL  = 1006;
    public static final int OVERDRAFT_EXCEEDED    = 1007;
    public static final int DB_ERROR              = 2001;
    public static final int FILE_ERROR            = 2002;
}
