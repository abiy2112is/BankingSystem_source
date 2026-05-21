package banking.handler;

import banking.exception.BankingException;
import banking.model.Bank;

import java.io.*;

/**
 * Handles all file-based persistence for the banking application.
 *
 * Uses Java Object Serialization (binary streams) to save the entire
 * Bank object graph to a single file, and restore it on the next run.
 *
 * Usage:
 *   FileHandler.save(bank, "bank.dat");
 *   Bank bank = FileHandler.load("bank.dat");
 */
public class FileHandler {

    /** Default file path used throughout the application */
    public static final String DEFAULT_PATH = "bank_data.dat";

    // Private constructor — this class should never be instantiated
    private FileHandler() {}

    // ── Core save / load ──────────────────────────────────────────────────────

    /**
     * Serializes and saves the Bank object to a binary file.
     *
     * @param bank  The Bank object to persist
     * @param path  File path to write to
     * @throws BankingException wrapping any I/O error
     */
    public static void save(Bank bank, String path) throws BankingException {
        try (ObjectOutputStream oos =
                     new ObjectOutputStream(new FileOutputStream(path))) {
            oos.writeObject(bank);
        } catch (IOException e) {
            throw new BankingException(
                    "Failed to save data: " + e.getMessage(),
                    BankingException.FILE_ERROR);
        }
    }

    /**
     * Deserializes and returns a Bank object from a binary file.
     * Returns {@code null} (no error) if the file does not exist yet —
     * this is expected on a fresh installation.
     *
     * @param path  File path to read from
     * @return the loaded Bank, or {@code null} if the file doesn't exist
     * @throws BankingException wrapping any I/O or class-not-found error
     */
    public static Bank load(String path) throws BankingException {
        File file = new File(path);
        if (!file.exists()) return null;   // First run — no data file yet

        try (ObjectInputStream ois =
                     new ObjectInputStream(new FileInputStream(file))) {
            return (Bank) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new BankingException(
                    "Failed to load data: " + e.getMessage(),
                    BankingException.FILE_ERROR);
        }
    }

    /**
     * Convenience overload — saves to the default path.
     *
     * @param bank  The Bank object to persist
     * @throws BankingException wrapping any I/O error
     */
    public static void save(Bank bank) throws BankingException {
        save(bank, DEFAULT_PATH);
    }

    /**
     * Convenience overload — loads from the default path.
     *
     * @return the loaded Bank, or {@code null} on first run
     * @throws BankingException wrapping any I/O or class error
     */
    public static Bank load() throws BankingException {
        return load(DEFAULT_PATH);
    }

    // ── Text export ───────────────────────────────────────────────────────────

    /**
     * Exports a plain-text report of the entire bank to a file.
     * Useful for human-readable backups.
     *
     * @param bank      The Bank to export
     * @param filePath  Destination text file
     * @throws BankingException wrapping any I/O error
     */
    public static void exportTextReport(Bank bank, String filePath) throws BankingException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write("=== " + bank.getName() + " — Customer Report ===");
            bw.newLine();
            bw.write("Address : " + bank.getAddress());
            bw.newLine();
            bw.write("Total customers : " + bank.getTotalCustomers());
            bw.newLine();
            bw.write("Total accounts  : " + bank.getTotalAccounts());
            bw.newLine();
            bw.write("=".repeat(50));
            bw.newLine();

            for (var customer : bank.getCustomers()) {
                bw.write("Customer : " + customer.getName()
                        + "  |  ID: " + customer.getCustomerId()
                        + "  |  Phone: " + customer.getPhone());
                bw.newLine();
                for (var account : customer.getAccounts()) {
                    bw.write("  Account: " + account.getAccountNumber()
                            + "  Type: " + account.getAccountType()
                            + "  Balance: " + String.format("%.2f ETB", account.getBalance()));
                    bw.newLine();
                }
                bw.write("-".repeat(50));
                bw.newLine();
            }
        } catch (IOException e) {
            throw new BankingException(
                    "Export failed: " + e.getMessage(),
                    BankingException.FILE_ERROR);
        }
    }
}
