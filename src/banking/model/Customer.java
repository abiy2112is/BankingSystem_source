package banking.model;

import banking.exception.BankingException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a bank customer.
 *
 * A customer can hold multiple accounts of any type.
 * Implements Serializable so the full customer object can be saved to a file.
 */
public class Customer implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    private String         customerId;    // Unique customer identifier
    private String         name;          // Full name
    private String         address;       // Physical address
    private String         phone;         // Contact phone number
    private String         email;         // Email address
    private String         password;      // Simple password for login (hashed in production)
    private List<Account>  accounts;      // All accounts belonging to this customer

    // Static counter for generating customer IDs
    private static int idCounter = 100;

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Creates a new Customer with the given personal details.
     *
     * @param name     Full name
     * @param address  Physical address
     * @param phone    Phone number
     * @param email    Email address
     * @param password Login password
     */
    public Customer(String name, String address, String phone,
                    String email, String password) {
        this.customerId = "CUST" + (++idCounter);
        this.name       = name;
        this.address    = address;
        this.phone      = phone;
        this.email      = email;
        this.password   = password;
        this.accounts   = new ArrayList<>();
    }

    // ── Account management ────────────────────────────────────────────────────

    /**
     * Opens a new account and links it to this customer.
     *
     * @param account  The account to add
     * @throws BankingException if an account with the same number already exists
     */
    public void openAccount(Account account) throws BankingException {
        for (Account a : accounts) {
            if (a.getAccountNumber().equals(account.getAccountNumber())) {
                throw new BankingException("Account already exists.",
                        BankingException.DUPLICATE_ACCOUNT);
            }
        }
        accounts.add(account);
    }

    /**
     * Closes and removes an account by its account number.
     *
     * @param accountNumber  The account to remove
     * @throws BankingException if no matching account is found
     */
    public void closeAccount(String accountNumber) throws BankingException {
        boolean removed = accounts.removeIf(
                a -> a.getAccountNumber().equals(accountNumber));
        if (!removed) {
            throw new BankingException("Account not found: " + accountNumber,
                    BankingException.ACCOUNT_NOT_FOUND);
        }
    }

    /**
     * Finds an account by number.
     *
     * @param accountNumber  Account to look up
     * @return the matching Account, or {@code null} if not found
     */
    public Account getAccount(String accountNumber) {
        for (Account a : accounts) {
            if (a.getAccountNumber().equals(accountNumber)) return a;
        }
        return null;
    }

    /**
     * Returns a read-only view of this customer's accounts.
     */
    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getCustomerId()              { return customerId; }
    public String getName()                    { return name; }
    public String getAddress()                 { return address; }
    public String getPhone()                   { return phone; }
    public String getEmail()                   { return email; }
    public String getPassword()                { return password; }

    public void setName(String name)           { this.name = name; }
    public void setAddress(String address)     { this.address = address; }
    public void setPhone(String phone)         { this.phone = phone; }
    public void setEmail(String email)         { this.email = email; }
    public void setPassword(String password)   { this.password = password; }

    /**
     * Validates a login attempt.
     *
     * @param inputPassword  Password entered by the user
     * @return true if the password matches
     */
    public boolean checkPassword(String inputPassword) {
        return this.password.equals(inputPassword);
    }

    /** Used in combo-boxes and list displays */
    @Override
    public String toString() {
        return customerId + " — " + name;
    }
}
