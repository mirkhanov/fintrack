package fintrack.ui;

import fintrack.model.Budget;
import fintrack.model.Category;
import fintrack.model.Expense;
import fintrack.model.Income;
import fintrack.model.Transaction;
import fintrack.model.TransactionType;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {

    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Budget> budgets = new ArrayList<>();
    private final TransactionTableModel transactionModel = new TransactionTableModel();
    private final JTable transactionTable = new JTable(transactionModel);
    private final JLabel balanceLabel = new JLabel();
    private final JComboBox<String> monthFilter = new JComboBox<>();
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All", "Income", "Expense"});
    private final DefaultTableModel budgetModel = new DefaultTableModel(new String[]{"Category", "Limit", "Spent", "Remaining"}, 0);
    private final DefaultTableModel reportModel = new DefaultTableModel(new String[]{"Category", "Total"}, 0);

    public MainFrame() {
        super("FinTrack");
        addSampleTransactions();
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        add(createTopPanel(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Transactions", createTransactionsPanel());
        tabs.addTab("Budgets", createBudgetsPanel());
        tabs.addTab("Reports", createReportsPanel());
        add(tabs, BorderLayout.CENTER);
        setJMenuBar(createMenuBar());
        refreshAll();
        setLocationRelativeTo(null);
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        balanceLabel.setFont(balanceLabel.getFont().deriveFont(Font.BOLD, 20f));
        panel.add(balanceLabel, BorderLayout.WEST);
        return panel;
    }

    private JPanel createTransactionsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("Month:"));
        monthFilter.addItem("All");
        for (int i = 0; i < 24; i++) monthFilter.addItem(YearMonth.now().minusMonths(i).toString());
        monthFilter.addActionListener(e -> refreshTransactions());
        typeFilter.addActionListener(e -> refreshTransactions());
        filters.add(monthFilter);
        filters.add(new JLabel("Type:"));
        filters.add(typeFilter);
        panel.add(filters, BorderLayout.NORTH);

        transactionTable.setFillsViewportHeight(true);
        transactionTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected && column == 3) {
                    String type = String.valueOf(table.getValueAt(row, 1));
                    component.setForeground("Income".equals(type) ? new Color(35, 145, 75) : new Color(190, 65, 65));
                }
                return component;
            }
        });
        panel.add(new JScrollPane(transactionTable), BorderLayout.CENTER);

        JButton add = new JButton("Add");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        add.addActionListener(e -> addTransaction());
        edit.addActionListener(e -> editTransaction());
        delete.addActionListener(e -> deleteTransaction());
        transactionTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) editTransaction();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createBudgetsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JTable table = new JTable(budgetModel);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected && row < budgets.size()) {
                    BigDecimal spent = spentFor(budgets.get(row).getCategory(), budgets.get(row).getMonth());
                    if (budgets.get(row).isExceeded(spent)) component.setForeground(new Color(190, 55, 55));
                }
                return component;
            }
        });
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton add = new JButton("Add budget");
        JButton delete = new JButton("Delete budget");
        add.addActionListener(e -> addBudget());
        delete.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0 && row < budgets.size()) {
                budgets.remove(row);
                refreshBudgets();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(delete);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JSpinner from = new JSpinner(new SpinnerDateModel());
        JSpinner to = new JSpinner(new SpinnerDateModel());
        from.setEditor(new JSpinner.DateEditor(from, "yyyy-MM-dd"));
        to.setEditor(new JSpinner.DateEditor(to, "yyyy-MM-dd"));
        top.add(new JLabel("From:")); top.add(from);
        top.add(new JLabel("To:")); top.add(to);
        JButton build = new JButton("Build report");
        build.addActionListener(e -> buildReport(from, to));
        top.add(build);
        panel.add(top, BorderLayout.NORTH);
        JTable table = new JTable(reportModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem importCsv = new JMenuItem("Import CSV...");
        JMenuItem exportCsv = new JMenuItem("Export CSV...");
        JMenuItem exit = new JMenuItem("Exit");
        importCsv.addActionListener(e -> importCsv());
        exportCsv.addActionListener(e -> exportCsv());
        exit.addActionListener(e -> dispose());
        file.add(importCsv); file.add(exportCsv); file.addSeparator(); file.add(exit);
        bar.add(file);
        JMenu view = new JMenu("View");
        JMenuItem dark = new JMenuItem("Dark mode");
        dark.addActionListener(e -> toggleDarkMode());
        view.add(dark);
        bar.add(view);
        return bar;
    }

    private void addTransaction() {
        TransactionDialog dialog = new TransactionDialog(this, null);
        dialog.setVisible(true);
        if (dialog.getResult() != null) {
            transactions.add(dialog.getResult());
            refreshAll();
        }
    }

    private void editTransaction() {
        int row = transactionTable.getSelectedRow();
        if (row < 0) return;
        Transaction old = transactionModel.getTransaction(transactionTable.convertRowIndexToModel(row));
        TransactionDialog dialog = new TransactionDialog(this, old);
        dialog.setVisible(true);
        if (dialog.getResult() != null) {
            transactions.set(transactions.indexOf(old), dialog.getResult());
            refreshAll();
        }
    }

    private void deleteTransaction() {
        int row = transactionTable.getSelectedRow();
        if (row < 0) return;
        int answer = JOptionPane.showConfirmDialog(this, "Delete selected transaction?", "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            transactions.remove(transactionModel.getTransaction(transactionTable.convertRowIndexToModel(row)));
            refreshAll();
        }
    }

    private void addBudget() {
        JComboBox<Category> category = new JComboBox<>();
        for (Category item : Category.values()) if (item.getType() == TransactionType.EXPENSE) category.addItem(item);
        JTextField limit = new JTextField("1000", 10);
        JTextField month = new JTextField(YearMonth.now().toString(), 10);
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Category")); form.add(category);
        form.add(new JLabel("Month (YYYY-MM)")); form.add(month);
        form.add(new JLabel("Limit")); form.add(limit);
        if (JOptionPane.showConfirmDialog(this, form, "Add budget", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                budgets.add(new Budget((Category) category.getSelectedItem(), YearMonth.parse(month.getText().trim()), new BigDecimal(limit.getText().trim())));
                refreshBudgets();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid budget", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void buildReport(JSpinner fromSpinner, JSpinner toSpinner) {
        LocalDate from = ((java.util.Date) fromSpinner.getValue()).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        LocalDate to = ((java.util.Date) toSpinner.getValue()).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        if (from.isAfter(to)) {
            JOptionPane.showMessageDialog(this, "Start date must not be after end date");
            return;
        }
        reportModel.setRowCount(0);
        java.util.Map<Category, BigDecimal> totals = new java.util.EnumMap<>(Category.class);
        for (Transaction transaction : transactions) {
            if (!transaction.getDate().isBefore(from) && !transaction.getDate().isAfter(to)
                    && transaction.getType() == TransactionType.EXPENSE) {
                totals.merge(transaction.getCategory(), transaction.getAmount(), BigDecimal::add);
            }
        }
        totals.forEach((category, total) -> reportModel.addRow(new Object[]{category, total}));
        List<Transaction> expenses = transactions.stream().filter(t -> t.getType() == TransactionType.EXPENSE
                && !t.getDate().isBefore(from) && !t.getDate().isAfter(to))
                .sorted((a, b) -> b.getAmount().compareTo(a.getAmount())).limit(5).toList();
        reportModel.addRow(new Object[]{"Top 5 expenses", ""});
        for (Transaction transaction : expenses) reportModel.addRow(new Object[]{transaction.getCategory(), transaction.getAmount()});
    }

    private void importCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(chooser.getSelectedFile()))) {
            String line;
            reader.readLine();
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length >= 5) {
                    TransactionType type = TransactionType.valueOf(parts[0].trim());
                    transactions.add(fintrack.model.TransactionFactory.create(type, new BigDecimal(parts[3].trim()),
                            Category.valueOf(parts[2].trim()), LocalDate.parse(parts[1].trim()), parts[4]));
                }
            }
            refreshAll();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Import error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("transactions.csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getParentFile(), file.getName() + ".csv");
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("type,date,category,amount,description\n");
            for (Transaction t : transactions) {
                writer.write(t.getType() + "," + t.getDate() + "," + t.getCategory().name() + "," + t.getAmount() + "," + t.getDescription().replace(",", " ") + "\n");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Export error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleDarkMode() {
        try {
            if (UIManager.getLookAndFeel().getName().toLowerCase().contains("dark")) {
                com.formdev.flatlaf.FlatLightLaf.setup();
            } else {
                com.formdev.flatlaf.FlatDarkLaf.setup();
            }
            com.formdev.flatlaf.FlatLaf.updateUI();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void refreshAll() {
        refreshTransactions();
        refreshBudgets();
        BigDecimal balance = transactions.stream().map(Transaction::signedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        balanceLabel.setText("Balance: " + balance.toPlainString());
    }

    private void refreshTransactions() {
        String month = (String) monthFilter.getSelectedItem();
        String type = (String) typeFilter.getSelectedItem();
        List<Transaction> filtered = transactions.stream().filter(t -> "All".equals(month) || YearMonth.from(t.getDate()).toString().equals(month))
                .filter(t -> "All".equals(type) || ("Income".equals(type) && t.getType() == TransactionType.INCOME)
                        || ("Expense".equals(type) && t.getType() == TransactionType.EXPENSE)).toList();
        transactionModel.setTransactions(filtered);
    }

    private void refreshBudgets() {
        budgetModel.setRowCount(0);
        for (Budget budget : budgets) {
            BigDecimal spent = spentFor(budget.getCategory(), budget.getMonth());
            budgetModel.addRow(new Object[]{budget.getCategory(), budget.getLimit(), spent, budget.remaining(spent)});
        }
    }

    private BigDecimal spentFor(Category category, YearMonth month) {
        return transactions.stream().filter(t -> t.getType() == TransactionType.EXPENSE && t.getCategory() == category
                && YearMonth.from(t.getDate()).equals(month)).map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void addSampleTransactions() {
        transactions.add(new Income(1, new BigDecimal("5000"), Category.SALARY, LocalDate.now().minusDays(5), "Monthly salary"));
        transactions.add(new Expense(2, new BigDecimal("35.50"), Category.FOOD, LocalDate.now().minusDays(2), "Lunch"));
        transactions.add(new Expense(3, new BigDecimal("120"), Category.TRANSPORT, LocalDate.now().minusDays(1), "Taxi and bus"));
        transactions.add(new Expense(4, new BigDecimal("450"), Category.RENT, LocalDate.now(), "Rent"));
        budgets.add(new Budget(Category.FOOD, YearMonth.now(), new BigDecimal("300")));
    }
}
