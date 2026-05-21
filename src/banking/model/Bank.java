package banking.model;

import banking.exception.BankingException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents the bank as a whole.
 *
 * Acts as the central domain object: holds all customers and exposes
 * methods to add, remove, update and search them.
 * Implements Serializable so the entire bank state can be persisted.
 */
public class Bank implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    private String         name;       // Bank name shown in the UI title bar
    private String         address;    // Head-office address
    private List<Customer> customers;  // All registered customers

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Creates a new Bank.
     *
     * @param name     Display name of the bank
     * @param address  Head-office address
     */
    public Bank(String name, String address) {
        this.name      = name;
        this.address   = address;
        this.customers = new ArrayList<>();
    }

    // ── Customer management ───────────────────────────────────────────────────

    /**
     * Registers a new customer.
     *
     * @param customer  The customer to add
     * @throws BankingException if a customer with the same ID already exists
     */
    public void addCustomer(Customer customer) throws BankingException {
        for (Customer c : customers) {
            if (c.getCustomerId().equals(customer.getCustomerId())) {
                throw new BankingException("Customer ID already exists.",
                        BankingException.DUPLICATE_ACCOUNT);
            }
        }
        customers.add(customer);
    }

    /**
     * Removes a customer by their ID.
     *
     * @param customerId  ID of the customer to remove
     * @throws BankingException if no customer with that ID is found
     */
    public void removeCustomer(String customerId) throws BankingException {
        boolean removed = customers.removeIf(c -> c.getCustomerId().equals(customerId));
        if (!removed) {
            throw new BankingException("Customer not found: " + customerId,
                    BankingException.CUSTOMER_NOT_FOUND);
        }
    }

    /**
     * Updates a customer's personal details in-place.
     *
     * @param customerId  ID of the customer to update
     * @param name        New name (or null to leave unchanged)
     * @param address     New address (or null to leave unchanged)
     * @param phone       New phone (or null to leave unchanged)
     * @param email       New email (or null to leave unchanged)
     * @throws BankingException if the customer is not found
     */
    public void updateCustomer(String customerId, String name, String address,
                               String phone, String email) throws BankingException {
        Customer c = searchCustomerById(customerId);
        if (name    != null && !name.isBlank())    c.setName(name);
        if (address != null && !address.isBlank()) c.setAddress(address);
        if (phone   != null && !phone.isBlank())   c.setPhone(phone);
        if (email   != null && !email.isBlank())   c.setEmail(email);
    }

    /**
     * Finds a customer by their exact ID.
     *
     * @param customerId  ID to search for
     * @return the matching Customer
     * @throws BankingException if not found
     */
    public Customer searchCustomerById(String customerId) throws BankingException {
        for (Customer c : customers) {
            if (c.getCustomerId().equalsIgnoreCase(customerId)) return c;
        }
        throw new BankingException("Customer not found: " + customerId,
                BankingException.CUSTOMER_NOT_FOUND);
    }

    /**
     * Returns all customers whose names contain the given search term
     * (case-insensitive partial match).
     *
     * @param namePart  Partial name to search for
     * @return list of matching customers (may be empty)
     */
    public List<Customer> searchCustomersByName(String namePart) {
        List<Customer> results = new ArrayList<>();
        for (Customer c : customers) {
            if (c.getName().toLowerCase().contains(namePart.toLowerCase())) {
                results.add(c);
            }
        }
        return results;
    }

    /**
     * Finds the account across all customers that has the given account number.
     *
     * @param accountNumber  Account number to find
     * @return the matching Account, or {@code null} if not found
     */
    public Account findAccount(String accountNumber) {
        for (Customer c : customers) {
            Account a = c.getAccount(accountNumber);
            if (a != null) return a;
        }
        return null;
    }

    /**
     * Returns a login-validated Customer, or {@code null} on failure.
     *
     * @param customerId  Customer ID entered at login
     * @param password    Password entered at login
     * @return the Customer if credentials match, otherwise null
     */
    public Customer login(String customerId, String password) {
        try {
            Customer c = searchCustomerById(customerId);
            return c.checkPassword(password) ? c : null;
        } catch (BankingException e) {
            return null;
        }
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String         getName()      { return name; }
    public String         getAddress()   { return address; }
    public List<Customer> getCustomers() { return Collections.unmodifiableList(customers); }

    public int getTotalCustomers()  { return customers.size(); }
    public int getTotalAccounts()   {
        int total = 0;
        for (Customer c : customers) total += c.getAccounts().size();
        return total;
    }
}
