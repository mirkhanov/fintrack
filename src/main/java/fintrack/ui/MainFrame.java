package fintrack.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import fintrack.dao.BudgetDao;
import fintrack.exception.DataAccessException;
import fintrack.service.CsvService;
import fintrack.service.CurrencyService;
import fintrack.service.DataChangeListener;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;

/**
 * Main window: balance on top, tabs Transactions / Budgets / Reports, File and View menus.
 * Observer: subscribes to {@link TransactionService} and refreshes everything when data changes.
 */
public class MainFrame extends JFrame implements DataChangeListener {

    private final TransactionService service;
    private final CsvService csv;
    private final JLabel balanceLabel = new JLabel();
    private final TransactionsPanel transactionsPanel;
    private final BudgetsPanel budgetsPanel;

    public MainFrame(TransactionService service, BudgetDao budgetDao, CsvService csv, CurrencyService currency) {
        super("FinTrack");
        this.service = service;
        this.csv = csv;
        this.transactionsPanel = new TransactionsPanel(service);
        this.budgetsPanel = new BudgetsPanel(service, budgetDao);

        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        balanceLabel.setFont(balanceLabel.getFont().deriveFont(Font.BOLD, 20f));
        balanceLabel.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        add(balanceLabel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Transactions", transactionsPanel);
        tabs.addTab("Budgets", budgetsPanel);
        tabs.addTab("Reports", new ReportsPanel(service, currency));
        add(tabs, BorderLayout.CENTER);
        setJMenuBar(createMenuBar());

        service.addListener(this);
        onDataChanged();
        setLocationRelativeTo(null);
    }

    /** Observer callback: any add/update/delete in the service lands here. */
    @Override
    public void onDataChanged() {
        balanceLabel.setText("Balance: " + service.balance().toPlainString() + " UZS");
        transactionsPanel.refresh();
        budgetsPanel.refresh();
    }

    private JMenuBar createMenuBar() {
        JMenuItem importCsv = new JMenuItem("Import CSV...");
        JMenuItem exportCsv = new JMenuItem("Export CSV...");
        JMenuItem exit = new JMenuItem("Exit");
        importCsv.addActionListener(e -> importCsv());
        exportCsv.addActionListener(e -> exportCsv());
        exit.addActionListener(e -> dispatchEvent(new java.awt.event.WindowEvent(this, java.awt.event.WindowEvent.WINDOW_CLOSING)));
        JMenu file = new JMenu("File");
        file.add(importCsv);
        file.add(exportCsv);
        file.addSeparator();
        file.add(exit);

        JCheckBoxMenuItem dark = new JCheckBoxMenuItem("Dark mode");
        dark.addActionListener(e -> setDarkMode(dark.isSelected()));
        JMenu view = new JMenu("View");
        view.add(dark);

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        bar.add(view);
        return bar;
    }

    private void setDarkMode(boolean dark) {
        if (dark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        FlatLaf.updateUI();
    }

    // ---------- CSV ----------

    private void importCsv() {
        JFileChooser chooser = csvChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        CsvService.ImportResult result;
        try {
            result = csv.importFrom(chooser.getSelectedFile().toPath());
        } catch (DataAccessException ex) {
            showError("Import error", ex.getMessage());
            return;
        }
        result.imported().forEach(service::add);
        String message = "Imported " + result.imported().size() + " transaction(s).";
        if (!result.errors().isEmpty()) {
            message += "\nSkipped:\n" + String.join("\n", result.errors());
        }
        JOptionPane.showMessageDialog(this, message, "Import finished", JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportCsv() {
        JFileChooser chooser = csvChooser();
        chooser.setSelectedFile(new File("transactions.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            csv.exportTo(service.findAll(), file.toPath());
        } catch (DataAccessException ex) {
            showError("Export error", ex.getMessage());
        }
    }

    private static JFileChooser csvChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        return chooser;
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
}
