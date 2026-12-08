package fintrack.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import fintrack.dao.BudgetDao;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import fintrack.service.DataChangeListener;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;

/**
 * Main window: balance on top, tabs Transactions / Budgets / Reports, File and View menus.
 * Observer: subscribes to {@link TransactionService} and refreshes everything when data changes.
 */
public class MainFrame extends JFrame implements DataChangeListener {

    private final TransactionService service;
    private final JLabel balanceLabel = new JLabel();
    private final TransactionsPanel transactionsPanel;
    private final BudgetsPanel budgetsPanel;

    public MainFrame(TransactionService service, BudgetDao budgetDao) {
        super("FinTrack");
        this.service = service;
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
        tabs.addTab("Reports", new ReportsPanel(service));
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
    // TODO replace with CsvService (#3); format already matches the spec: type,amount,category,date,description

    private void importCsv() {
        JFileChooser chooser = csvChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        int imported = 0;
        StringBuilder errors = new StringBuilder();
        try (BufferedReader reader = Files.newBufferedReader(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            reader.readLine(); // header
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                try {
                    String[] p = line.split(",", 5);
                    service.add(TransactionFactory.create(TransactionType.valueOf(p[0].trim()),
                            new BigDecimal(p[1].trim()), Category.valueOf(p[2].trim()),
                            LocalDate.parse(p[3].trim()), p.length > 4 ? p[4] : ""));
                    imported++;
                } catch (RuntimeException ex) { // one bad row must not stop the import
                    errors.append("Line ").append(lineNo).append(": ").append(ex.getMessage()).append('\n');
                }
            }
        } catch (IOException ex) {
            showError("Import error", "Could not read file: " + ex.getMessage());
            return;
        }
        String message = "Imported " + imported + " transaction(s).";
        if (!errors.isEmpty()) {
            message += "\nSkipped:\n" + errors;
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
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write("type,amount,category,date,description\n");
            for (Transaction t : service.findAll()) {
                writer.write(t.getType().name() + "," + t.getAmount().toPlainString() + "," + t.getCategory().name()
                        + "," + t.getDate() + "," + t.getDescription().replace('\n', ' ') + "\n");
            }
        } catch (IOException ex) {
            showError("Export error", "Could not write file: " + ex.getMessage());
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
