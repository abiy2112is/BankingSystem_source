package banking;

import com.formdev.flatlaf.FlatDarkLaf;
import banking.exception.BankingException;
import banking.gui.GUI;
import banking.handler.FileHandler;
import banking.model.Bank;
import javax.swing.*;

/**
 * Entry point for the Banking System application.
 *
 * What it does:
 *   1. Tries to load a previously saved Bank object from "bank_data.dat".
 *   2. If no file exists (first run), creates a fresh Bank.
 *   3. Launches the GUI on the Swing Event Dispatch Thread (EDT).
 */
public class Main {

    public static void main(String[] args) {

// Activate FlatLaf Dark Theme
    try {
        FlatDarkLaf.setup();
    } 
    catch (Exception e) {
        System.err.println("Failed to initialize FlatLaf: " + e.getMessage());
    }

        // Load or create the Bank on the EDT
        SwingUtilities.invokeLater(() -> {

            Bank bank = null;

            // ── Step 1: Try to load saved data ────────────────────────────────
            try {
                bank = FileHandler.load();
                if (bank != null) {
                    System.out.println("Data loaded from " + FileHandler.DEFAULT_PATH);
                }
            } catch (BankingException e) {
                System.err.println("Could not load data file: " + e.getMessage());
                // Non-fatal — we will create a fresh Bank below
            }

            // ── Step 2: If no saved data, start fresh ─────────────────────────
            if (bank == null) {
                bank = new Bank("Debo Bank", "Addis Ababa, Ethiopia");
                System.out.println("No saved data found — starting fresh.");
            }

            // ── Step 3: Launch the GUI ────────────────────────────────────────
            new GUI(bank);
        });
    }
}
