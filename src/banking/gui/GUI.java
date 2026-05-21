package banking.gui;

import banking.exception.BankingException;
import banking.handler.DatabaseHandler;
import banking.handler.FileHandler;
import banking.model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * Main graphical user interface for the Banking System.
 *
 * Screens:
 *   1. Login  — customer ID + password, or Admin button
 *   2. Admin  — register/remove customers, view all accounts
 *   3. Dashboard — tabbed panel for Deposit, Withdraw, Transfer,
 *                  New Account, Transactions, Apply Interest, DB Sync
 */
public class GUI extends JFrame implements ActionListener {

    // ── State ─────────────────────────────────────────────────────────────────

    private Bank            bank;           // The central domain object
    private Customer        loggedIn;       // Currently authenticated customer
    private DatabaseHandler dbHandler;      // JDBC helper

    // ── Colour palette ────────────────────────────────────────────────────────
    private static final Color C_PRIMARY   = new Color(0x1A3C5E);  // dark navy
    private static final Color C_ACCENT    = new Color(0x2980B9);  // medium blue
    private static final Color C_SUCCESS   = new Color(0x27AE60);  // green
    private static final Color C_DANGER    = new Color(0xC0392B);  // red
    private static final Color C_BG        = new Color(0xF4F6F8);  // light grey bg
    private static final Color C_WHITE     = Color.WHITE;
    private static final Color C_TEXT      = new Color(0x2C3E50);  // dark text

    // ── Fonts ─────────────────────────────────────────────────────────────────
    private static final Font F_TITLE  = new Font("Segoe UI", Font.BOLD,  20);
    private static final Font F_LABEL  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_BOLD   = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font F_SMALL  = new Font("Segoe UI", Font.PLAIN, 11);

    // ── Card-layout panel ─────────────────────────────────────────────────────
    private CardLayout  cardLayout;
    private JPanel      mainPanel;

    // Shared UI pieces updated after actions
    private JLabel      lblWelcome;
    private JLabel      lblBalance;
    private JComboBox<String> cmbAccounts;  // Accounts belonging to logged-in customer

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Builds and displays the application window.
     *
     * @param bank  The Bank object loaded (or freshly created) by Main
     */
    public GUI(Bank bank) {
        this.bank      = bank;
        this.dbHandler = new DatabaseHandler();

        // Try to connect to the database; non-fatal if it fails
        try { dbHandler.connect(); }
        catch (BankingException e) { showInfo("DB Notice", e.getMessage()); }

        setTitle(bank.getName() + " — Banking System");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(780, 560);
        setMinimumSize(new Dimension(700, 480));
        setLocationRelativeTo(null);
        setBackground(C_BG);

        // Save data when the user closes the window
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitApp(); }
        });

        buildUI();
        setVisible(true);
    }

    // ── UI construction ───────────────────────────────────────────────────────

    /** Assembles the complete UI inside this JFrame */
    private void buildUI() {
        cardLayout = new CardLayout();
        mainPanel  = new JPanel(cardLayout);
        mainPanel.setBackground(C_BG);

        mainPanel.add(buildLoginScreen(),     "LOGIN");
        mainPanel.add(buildAdminScreen(),     "ADMIN");
        mainPanel.add(buildDashboardScreen(), "DASHBOARD");

        add(mainPanel);
        cardLayout.show(mainPanel, "LOGIN");
    }

    // ── Login screen ──────────────────────────────────────────────────────────

    private JPanel buildLoginScreen() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(C_BG);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(C_WHITE);
        card.setBorder(new EmptyBorder(36, 48, 36, 48));
        card.setMaximumSize(new Dimension(360, 400));

        // Logo / bank name
        JLabel lblTitle = new JLabel(bank.getName(), SwingConstants.CENTER);
        lblTitle.setFont(F_TITLE);
        lblTitle.setForeground(C_PRIMARY);
        lblTitle.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Secure Banking Portal", SwingConstants.CENTER);
        lblSub.setFont(F_SMALL);
        lblSub.setForeground(C_ACCENT);
        lblSub.setAlignmentX(CENTER_ALIGNMENT);

        // Fields
        JTextField  tfId   = styledField(16);
        JPasswordField tfPw = new JPasswordField(16);
        stylePwField(tfPw);

        JButton btnLogin = styledButton("Login", C_ACCENT);
        btnLogin.setAlignmentX(CENTER_ALIGNMENT);

        JButton btnAdmin = styledButton("Admin Panel", C_PRIMARY);
        btnAdmin.setAlignmentX(CENTER_ALIGNMENT);

        // Login action
        ActionListener loginAction = e -> {
            String id  = tfId.getText().trim();
            String pw  = new String(tfPw.getPassword());
            Customer c = bank.login(id, pw);
            if (c == null) {
                showError("Login Failed", "Invalid Customer ID or password.");
            } else {
                loggedIn = c;
                refreshDashboard();
                cardLayout.show(mainPanel, "DASHBOARD");
            }
        };
        btnLogin.addActionListener(loginAction);
        tfPw.addActionListener(loginAction);    // Enter key in password field

        // Admin panel (no password for this demo)
        btnAdmin.addActionListener(e -> {
            refreshAdminTable();
            cardLayout.show(mainPanel, "ADMIN");
        });

        // Layout
        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 4)));
        card.add(lblSub);
        card.add(Box.createRigidArea(new Dimension(0, 24)));
        card.add(formRow("Customer ID", tfId));
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(formRow("Password", tfPw));
        card.add(Box.createRigidArea(new Dimension(0, 20)));
        card.add(btnLogin);
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(btnAdmin);

        outer.add(card);
        return outer;
    }

    // ── Admin screen ──────────────────────────────────────────────────────────

    private DefaultTableModel adminTableModel;

    private JPanel buildAdminScreen() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(C_BG);
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Header
        JLabel title = new JLabel("Admin Panel — Customer Management");
        title.setFont(F_TITLE); title.setForeground(C_PRIMARY);

        JButton btnBack = styledButton("← Back to Login", C_PRIMARY);
        btnBack.addActionListener(e -> cardLayout.show(mainPanel, "LOGIN"));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(C_BG);
        topBar.add(title, BorderLayout.WEST);
        topBar.add(btnBack, BorderLayout.EAST);
        panel.add(topBar, BorderLayout.NORTH);

        // Customer table
        String[] cols = {"Customer ID", "Name", "Phone", "Email", "Accounts"};
        adminTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(adminTableModel);
        styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        // Button bar
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setBackground(C_BG);

        JButton btnAdd    = styledButton("+ Register Customer",  C_SUCCESS);
        JButton btnDelete = styledButton("✕ Remove Customer",    C_DANGER);
        JButton btnSync   = styledButton("⟳ Sync to Database",   C_ACCENT);
        JButton btnExport = styledButton("↓ Export Text Report", C_PRIMARY);

        btnAdd.addActionListener(e -> showRegisterDialog());
        btnDelete.addActionListener(e -> deleteSelectedCustomer(table));
        btnSync.addActionListener(e -> syncToDatabase());
        btnExport.addActionListener(e -> exportReport());

        btnRow.add(btnAdd);
        btnRow.add(btnDelete);
        btnRow.add(btnSync);
        btnRow.add(btnExport);
        panel.add(btnRow, BorderLayout.SOUTH);

        return panel;
    }

    /** Reloads the admin table from the Bank object */
    private void refreshAdminTable() {
        adminTableModel.setRowCount(0);
        for (Customer c : bank.getCustomers()) {
            adminTableModel.addRow(new Object[]{
                    c.getCustomerId(), c.getName(), c.getPhone(),
                    c.getEmail(), c.getAccounts().size()
            });
        }
    }

    /** Opens a dialog to register a new customer */
    private void showRegisterDialog() {
        JTextField tfName  = styledField(20);
        JTextField tfAddr  = styledField(20);
        JTextField tfPhone = styledField(20);
        JTextField tfEmail = styledField(20);
        JPasswordField tfPw = new JPasswordField(20); stylePwField(tfPw);

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Full Name:")); form.add(tfName);
        form.add(new JLabel("Address:"));  form.add(tfAddr);
        form.add(new JLabel("Phone:"));    form.add(tfPhone);
        form.add(new JLabel("Email:"));    form.add(tfEmail);
        form.add(new JLabel("Password:")); form.add(tfPw);

        int result = JOptionPane.showConfirmDialog(this, form,
                "Register New Customer", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                if (tfName.getText().isBlank()) throw new BankingException("Name is required.");
                Customer c = new Customer(
                        tfName.getText().trim(),
                        tfAddr.getText().trim(),
                        tfPhone.getText().trim(),
                        tfEmail.getText().trim(),
                        new String(tfPw.getPassword()));
                bank.addCustomer(c);
                saveData();
                refreshAdminTable();
                showInfo("Success", "Customer registered. ID: " + c.getCustomerId());
            } catch (BankingException ex) {
                showError("Error", ex.getMessage());
            }
        }
    }

    /** Removes the customer selected in the admin table */
    private void deleteSelectedCustomer(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) { showError("No Selection", "Please select a customer first."); return; }
        String id = (String) adminTableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove customer " + id + "? This cannot be undone.",
                "Confirm Removal", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                bank.removeCustomer(id);
                saveData();
                refreshAdminTable();
            } catch (BankingException ex) { showError("Error", ex.getMessage()); }
        }
    }

    // ── Dashboard screen ──────────────────────────────────────────────────────

    private JPanel buildDashboardScreen() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(C_BG);

        panel.add(buildDashboardHeader(), BorderLayout.NORTH);
        panel.add(buildDashboardTabs(),   BorderLayout.CENTER);

        return panel;
    }

    /** Top strip with welcome message, balance, and logout button */
    private JPanel buildDashboardHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(C_PRIMARY);
        header.setBorder(new EmptyBorder(10, 20, 10, 20));

        lblWelcome = new JLabel("Welcome");
        lblWelcome.setFont(F_BOLD); lblWelcome.setForeground(C_WHITE);

        lblBalance = new JLabel("Balance: —");
        lblBalance.setFont(F_BOLD); lblBalance.setForeground(C_WHITE);

        JButton btnLogout = styledButton("Logout", C_DANGER);
        btnLogout.addActionListener(e -> {
            loggedIn = null;
            cardLayout.show(mainPanel, "LOGIN");
        });

        header.add(lblWelcome, BorderLayout.WEST);
        header.add(lblBalance, BorderLayout.CENTER);
        header.add(btnLogout,  BorderLayout.EAST);
        return header;
    }

    /** Tabbed pane with all customer operations */
    private JTabbedPane buildDashboardTabs() {
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.LEFT);
        tabs.setFont(F_LABEL);
        tabs.setBackground(C_WHITE);

        tabs.addTab("💰 Deposit",       buildDepositTab());
        tabs.addTab("💸 Withdraw",      buildWithdrawTab());
        tabs.addTab("🔄 Transfer",      buildTransferTab());
        tabs.addTab("📋 Transactions",  buildHistoryTab());
        tabs.addTab("➕ New Account",   buildNewAccountTab());
        tabs.addTab("📈 Apply Interest",buildInterestTab());
        tabs.addTab("🗄  Database",      buildDatabaseTab());

        return tabs;
    }

    // ── Deposit tab ───────────────────────────────────────────────────────────

    private JTextField tfDepositAmt;
    private JComboBox<String> cmbDepositAcc;

    private JPanel buildDepositTab() {
        JPanel p = tabPanel();
        cmbDepositAcc = styledCombo();

        tfDepositAmt = styledField(14);
        JButton btn = styledButton("Deposit", C_SUCCESS);
        btn.addActionListener(this);
        btn.setActionCommand("DEPOSIT");

        p.add(formRow("Account", cmbDepositAcc));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("Amount (ETB)", tfDepositAmt));
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(centered(btn));
        return p;
    }

    // ── Withdraw tab ──────────────────────────────────────────────────────────

    private JTextField tfWithdrawAmt;
    private JComboBox<String> cmbWithdrawAcc;

    private JPanel buildWithdrawTab() {
        JPanel p = tabPanel();
        cmbWithdrawAcc = styledCombo();

        tfWithdrawAmt = styledField(14);
        JButton btn = styledButton("Withdraw", C_DANGER);
        btn.addActionListener(this);
        btn.setActionCommand("WITHDRAW");

        p.add(formRow("Account", cmbWithdrawAcc));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("Amount (ETB)", tfWithdrawAmt));
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(centered(btn));
        return p;
    }

    // ── Transfer tab ──────────────────────────────────────────────────────────

    private JTextField tfTransferAmt, tfTargetAccNo;
    private JComboBox<String> cmbTransferFrom;

    private JPanel buildTransferTab() {
        JPanel p = tabPanel();
        cmbTransferFrom = styledCombo();
        tfTransferAmt   = styledField(14);
        tfTargetAccNo   = styledField(14);

        JButton btn = styledButton("Transfer", C_ACCENT);
        btn.addActionListener(this);
        btn.setActionCommand("TRANSFER");

        p.add(formRow("From Account",     cmbTransferFrom));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("To Account No.",   tfTargetAccNo));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("Amount (ETB)",     tfTransferAmt));
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(centered(btn));
        return p;
    }

    // ── Transaction history tab ───────────────────────────────────────────────

    private DefaultTableModel txnTableModel;
    private JComboBox<String> cmbTxnAcc;

    private JPanel buildHistoryTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(C_WHITE);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));

        cmbTxnAcc = styledCombo();
        JButton btnLoad = styledButton("Load", C_ACCENT);
        btnLoad.addActionListener(e -> loadTransactionHistory());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setBackground(C_WHITE);
        top.add(new JLabel("Account: ")); top.add(cmbTxnAcc); top.add(btnLoad);

        String[] cols = {"TxnID", "Type", "Amount", "Balance After", "Date", "Note"};
        txnTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(txnTableModel);
        styleTable(table);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }

    // ── New account tab ───────────────────────────────────────────────────────

    private JTextField tfNewAccDeposit, tfNewAccRate, tfFdTenure;
    private JComboBox<String> cmbAccType;

    private JPanel buildNewAccountTab() {
        JPanel p = tabPanel();
        String[] types = {"Savings", "Current", "Fixed Deposit"};
        cmbAccType      = new JComboBox<>(types);
        styleComboBox(cmbAccType);
        tfNewAccDeposit = styledField(14);
        tfNewAccRate    = styledField(14);
        tfFdTenure      = styledField(14);

        JLabel lblTenure = new JLabel("Tenure (months) — FD only:");
        lblTenure.setFont(F_LABEL);

        JButton btn = styledButton("Open Account", C_SUCCESS);
        btn.addActionListener(this);
        btn.setActionCommand("NEW_ACCOUNT");

        p.add(formRow("Account Type",  cmbAccType));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("Initial Deposit", tfNewAccDeposit));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow("Interest Rate %", tfNewAccRate));
        p.add(Box.createRigidArea(new Dimension(0, 10)));
        p.add(formRow(lblTenure, tfFdTenure));
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(centered(btn));
        return p;
    }

    // ── Apply interest tab ────────────────────────────────────────────────────

    private JComboBox<String> cmbInterestAcc;

    private JPanel buildInterestTab() {
        JPanel p = tabPanel();
        cmbInterestAcc = styledCombo();

        JButton btn = styledButton("Apply Interest / Fees", C_ACCENT);
        btn.addActionListener(this);
        btn.setActionCommand("APPLY_INTEREST");

        p.add(formRow("Account", cmbInterestAcc));
        p.add(Box.createRigidArea(new Dimension(0, 20)));
        p.add(centered(btn));

        JLabel note = new JLabel("<html><i>Savings: adds interest.<br>"
                + "Current: charges overdraft fee if balance &lt; 0.<br>"
                + "Fixed Deposit: credits compound interest.</i></html>");
        note.setFont(F_SMALL);
        note.setForeground(Color.GRAY);
        note.setBorder(new EmptyBorder(16, 0, 0, 0));
        p.add(note);
        return p;
    }

    // ── Database tab ──────────────────────────────────────────────────────────

    private JTextArea taDbOut;

    private JPanel buildDatabaseTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(C_WHITE);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));

        taDbOut = new JTextArea();
        taDbOut.setFont(new Font("Monospaced", Font.PLAIN, 12));
        taDbOut.setEditable(false);

        JButton btnSync = styledButton("⟳ Sync all data to Database", C_ACCENT);
        btnSync.addActionListener(this);
        btnSync.setActionCommand("DB_SYNC");

        JButton btnQuery = styledButton("▶ Run Summary Query", C_PRIMARY);
        btnQuery.addActionListener(this);
        btnQuery.setActionCommand("DB_QUERY");

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setBackground(C_WHITE);
        btnRow.add(btnSync); btnRow.add(btnQuery);

        p.add(btnRow,                       BorderLayout.NORTH);
        p.add(new JScrollPane(taDbOut),     BorderLayout.CENTER);
        return p;
    }

    // ── ActionListener dispatch ───────────────────────────────────────────────

    @Override
    public void actionPerformed(ActionEvent e) {
        switch (e.getActionCommand()) {
            case "DEPOSIT"        -> doDeposit();
            case "WITHDRAW"       -> doWithdraw();
            case "TRANSFER"       -> doTransfer();
            case "NEW_ACCOUNT"    -> doOpenNewAccount();
            case "APPLY_INTEREST" -> doApplyInterest();
            case "DB_SYNC"        -> syncToDatabase();
            case "DB_QUERY"       -> runDbQuery();
        }
    }

    // ── Operation handlers ────────────────────────────────────────────────────

    private void doDeposit() {
        try {
            Account acc = selectedAccount(cmbDepositAcc);
            double  amt = parseAmount(tfDepositAmt.getText());
            acc.deposit(amt);
            saveData();
            refreshDashboard();
            showInfo("Deposit Successful",
                    String.format("%.2f ETB deposited.\nNew balance: %.2f ETB",
                            amt, acc.getBalance()));
            tfDepositAmt.setText("");
        } catch (BankingException ex) { showError("Deposit Failed", ex.getMessage()); }
    }

    private void doWithdraw() {
        try {
            Account acc = selectedAccount(cmbWithdrawAcc);
            double  amt = parseAmount(tfWithdrawAmt.getText());
            acc.withdraw(amt);
            saveData();
            refreshDashboard();
            showInfo("Withdrawal Successful",
                    String.format("%.2f ETB withdrawn.\nNew balance: %.2f ETB",
                            amt, acc.getBalance()));
            tfWithdrawAmt.setText("");
        } catch (BankingException ex) { showError("Withdrawal Failed", ex.getMessage()); }
    }

    private void doTransfer() {
        try {
            Account from   = selectedAccount(cmbTransferFrom);
            String  toNo   = tfTargetAccNo.getText().trim().toUpperCase();
            Account target = bank.findAccount(toNo);
            if (target == null) throw new BankingException("Target account not found: " + toNo);
            if (target == from) throw new BankingException("Cannot transfer to the same account.");
            double amt = parseAmount(tfTransferAmt.getText());
            from.transfer(target, amt);
            saveData();
            refreshDashboard();
            showInfo("Transfer Successful",
                    String.format("%.2f ETB transferred to %s.\nYour balance: %.2f ETB",
                            amt, toNo, from.getBalance()));
            tfTransferAmt.setText(""); tfTargetAccNo.setText("");
        } catch (BankingException ex) { showError("Transfer Failed", ex.getMessage()); }
    }

    private void doOpenNewAccount() {
        try {
            String type    = (String) cmbAccType.getSelectedItem();
            double deposit = parseAmount(tfNewAccDeposit.getText());
            double rate    = parseRate(tfNewAccRate.getText());

            Account newAcc;
            switch (type) {
                case "Savings" ->
                    newAcc = new SavingsAccount(deposit, rate, loggedIn.getCustomerId(), 100.0);
                case "Current" ->
                    newAcc = new CurrentAccount(deposit, loggedIn.getCustomerId(), 5000.0);
                case "Fixed Deposit" -> {
                    int tenure = parseTenure(tfFdTenure.getText());
                    newAcc = new FixedDepositAccount(deposit, rate, loggedIn.getCustomerId(), tenure);
                }
                default -> throw new BankingException("Unknown account type.");
            }

            loggedIn.openAccount(newAcc);
            saveData();
            refreshDashboard();
            showInfo("Account Opened", "New account: " + newAcc.getAccountNumber());
            tfNewAccDeposit.setText(""); tfNewAccRate.setText(""); tfFdTenure.setText("");
        } catch (BankingException ex) { showError("Account Creation Failed", ex.getMessage()); }
    }

    private void doApplyInterest() {
        try {
            Account acc = selectedAccount(cmbInterestAcc);
            double before = acc.getBalance();
            acc.applyInterest();
            double after  = acc.getBalance();
            saveData();
            refreshDashboard();
            showInfo("Interest / Fee Applied",
                    String.format("Balance before: %.2f ETB\nBalance after:  %.2f ETB",
                            before, after));
        } catch (BankingException ex) { showError("Error", ex.getMessage()); }
    }

    private void loadTransactionHistory() {
        try {
            Account acc = selectedAccount(cmbTxnAcc);
            txnTableModel.setRowCount(0);
            for (Transaction t : acc.getHistory()) {
                txnTableModel.addRow(new Object[]{
                        t.getTransactionId(),
                        t.getType(),
                        String.format("%.2f", t.getAmount()),
                        String.format("%.2f", t.getBalanceAfter()),
                        t.getTimestamp().toString().replace("T", " "),
                        t.getDescription()
                });
            }
        } catch (BankingException ex) { showError("Error", ex.getMessage()); }
    }

    private void syncToDatabase() {
        if (!dbHandler.isConnected()) {
            showError("Not Connected", "Database is not connected. Check sqlite-jdbc.jar is present.");
            return;
        }
        try {
            for (Customer c : bank.getCustomers()) {
                dbHandler.upsertCustomer(c);
                for (Account a : c.getAccounts()) {
                    dbHandler.upsertAccount(a);
                }
            }
            showInfo("Sync Complete", "All customer and account data synced to database.");
        } catch (BankingException ex) { showError("Sync Failed", ex.getMessage()); }
    }

    private void runDbQuery() {
        if (!dbHandler.isConnected()) {
            taDbOut.setText("Database not connected.");
            return;
        }
        taDbOut.setText(dbHandler.getFullSummary());
    }

    private void exportReport() {
        try {
            FileHandler.exportTextReport(bank, "bank_report.txt");
            showInfo("Export Done", "Report saved to: bank_report.txt");
        } catch (BankingException ex) { showError("Export Failed", ex.getMessage()); }
    }

    // ── Dashboard helpers ─────────────────────────────────────────────────────

    /**
     * Called whenever the logged-in customer or their accounts change.
     * Refreshes the header labels and all account combo-boxes.
     */
    private void refreshDashboard() {
        if (loggedIn == null) return;

        lblWelcome.setText("Welcome, " + loggedIn.getName()
                + "  |  ID: " + loggedIn.getCustomerId());

        // Total balance across all accounts
        double total = loggedIn.getAccounts().stream()
                .mapToDouble(Account::getBalance).sum();
        lblBalance.setText(String.format("Total Balance: %.2f ETB", total));

        // Rebuild every combo-box that shows this customer's accounts
        String[] accItems = loggedIn.getAccounts().stream()
                .map(a -> a.getAccountNumber() + " (" + a.getAccountType() + ")")
                .toArray(String[]::new);

        for (JComboBox<String> cmb : new JComboBox[]{
                cmbDepositAcc, cmbWithdrawAcc, cmbTransferFrom,
                cmbTxnAcc, cmbInterestAcc}) {
            cmb.removeAllItems();
            for (String s : accItems) cmb.addItem(s);
        }
    }

    // ── Input / selection helpers ─────────────────────────────────────────────

    /**
     * Returns the Account corresponding to the item selected in a combo-box.
     *
     * @throws BankingException if no item is selected or account is not found
     */
    private Account selectedAccount(JComboBox<String> cmb) throws BankingException {
        String item = (String) cmb.getSelectedItem();
        if (item == null || item.isBlank())
            throw new BankingException("Please select an account first.");
        String accNo = item.split(" ")[0];  // "ACC1001 (Savings)" → "ACC1001"
        Account acc = loggedIn.getAccount(accNo);
        if (acc == null)
            throw new BankingException("Account not found: " + accNo,
                    BankingException.ACCOUNT_NOT_FOUND);
        return acc;
    }

    private double parseAmount(String text) throws BankingException {
        try {
            double v = Double.parseDouble(text.trim());
            if (v <= 0) throw new BankingException("Amount must be greater than zero.",
                    BankingException.INVALID_AMOUNT);
            return v;
        } catch (NumberFormatException e) {
            throw new BankingException("Please enter a valid number for the amount.",
                    BankingException.INVALID_AMOUNT);
        }
    }

    private double parseRate(String text) throws BankingException {
        try { return Double.parseDouble(text.trim()); }
        catch (NumberFormatException e) {
            throw new BankingException("Please enter a valid interest rate.", BankingException.INVALID_AMOUNT);
        }
    }

    private int parseTenure(String text) throws BankingException {
        try {
            int v = Integer.parseInt(text.trim());
            if (v <= 0) throw new BankingException("Tenure must be at least 1 month.");
            return v;
        } catch (NumberFormatException e) {
            throw new BankingException("Please enter a whole number for tenure.", BankingException.INVALID_AMOUNT);
        }
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    /** Saves the bank object to the data file silently */
    private void saveData() {
        try { FileHandler.save(bank); }
        catch (BankingException ex) {
            showError("Save Error", "Could not save data: " + ex.getMessage());
        }
    }

    /** Asks the user to confirm exit, saves data, then quits */
    private void exitApp() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Save and exit?", "Exit", JOptionPane.YES_NO_CANCEL_OPTION);
        if (confirm == JOptionPane.YES_OPTION)    { saveData(); System.exit(0); }
        else if (confirm == JOptionPane.NO_OPTION) { System.exit(0); }
        // CANCEL — do nothing, keep the app open
    }

    // ── UI factory helpers ────────────────────────────────────────────────────

    private JPanel tabPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(C_WHITE);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));
        return p;
    }

    private JPanel formRow(String label, JComponent field) {
        return formRow(new JLabel(label), field);
    }

    private JPanel formRow(JComponent label, JComponent field) {
        if (label instanceof JLabel lbl) { lbl.setFont(F_LABEL); lbl.setForeground(C_TEXT); }
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(C_WHITE);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        ((JComponent) row.getComponent(0)).setPreferredSize(new Dimension(160, 30));
        return row;
    }

    private JPanel centered(JComponent comp) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER));
        p.setBackground(C_WHITE);
        p.add(comp);
        return p;
    }

    private JTextField styledField(int cols) {
        JTextField tf = new JTextField(cols);
        tf.setFont(F_LABEL);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCCCCCC)),
                new EmptyBorder(4, 8, 4, 8)));
        return tf;
    }

    private void stylePwField(JPasswordField pf) {
        pf.setFont(F_LABEL);
        pf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCCCCCC)),
                new EmptyBorder(4, 8, 4, 8)));
    }

    private JButton styledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(F_BOLD);
        btn.setBackground(bg);
        btn.setForeground(C_WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    private JComboBox<String> styledCombo() {
        JComboBox<String> cmb = new JComboBox<>();
        styleComboBox(cmb);
        return cmb;
    }

    private void styleComboBox(JComboBox<?> cmb) {
        cmb.setFont(F_LABEL);
        cmb.setBackground(C_WHITE);
    }

    private void styleTable(JTable table) {
        table.setFont(F_SMALL);
        table.setRowHeight(24);
        table.getTableHeader().setFont(F_BOLD);
        table.getTableHeader().setBackground(C_PRIMARY);
        table.getTableHeader().setForeground(C_WHITE);
        table.setGridColor(new Color(0xE0E0E0));
        table.setSelectionBackground(new Color(0xD0E8F8));
    }

    private void showInfo(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }
}
