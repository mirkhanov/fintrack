package fintrack.ui;

import fintrack.model.TransactionType;
import fintrack.service.CurrencyService;
import fintrack.service.Report;
import fintrack.service.ReportBuilder;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/** "Reports" tab: expenses per category, top 5 expenses and the total converted to another currency. */
class ReportsPanel extends JPanel {

    private static final String BASE = "UZS";

    private final TransactionService service;
    private final CurrencyService currency;
    private final JComboBox<String> currencyBox = new JComboBox<>(new String[]{BASE, "USD", "EUR", "RUB", "KZT"});
    private final JLabel totalLabel = new JLabel(" ");
    private BigDecimal total = BigDecimal.ZERO;
    private final JSpinner fromSpinner = dateSpinner(LocalDate.now().withDayOfMonth(1));
    private final JSpinner toSpinner = dateSpinner(LocalDate.now());
    private final DefaultTableModel byCategory = readOnlyModel("Category", "Total");
    private final DefaultTableModel topExpenses = readOnlyModel("Date", "Category", "Amount", "Description");

    ReportsPanel(TransactionService service, CurrencyService currency) {
        super(new BorderLayout(8, 8));
        this.service = service;
        this.currency = currency;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton build = new JButton("Build report");
        build.addActionListener(e -> buildReport());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("From:"));
        top.add(fromSpinner);
        top.add(new JLabel("To:"));
        top.add(toSpinner);
        top.add(build);
        top.add(new JLabel("   Show total in:"));
        top.add(currencyBox);
        currencyBox.addActionListener(e -> showTotal());
        add(top, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, 12, 0));
        tables.add(titled("Expenses by category", new JTable(byCategory)));
        tables.add(titled("Top 5 expenses", new JTable(topExpenses)));
        add(tables, BorderLayout.CENTER);

        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 15f));
        add(totalLabel, BorderLayout.SOUTH);
    }

    private void buildReport() {
        Report report;
        try {
            report = new ReportBuilder(service.findAll())
                    .from(Dates.toLocalDate((Date) fromSpinner.getValue()))
                    .to(Dates.toLocalDate((Date) toSpinner.getValue()))
                    .type(TransactionType.EXPENSE)
                    .build();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid period", JOptionPane.ERROR_MESSAGE);
            return;
        }
        byCategory.setRowCount(0);
        report.totalByCategory().forEach((category, sum) -> byCategory.addRow(new Object[]{category, sum}));
        topExpenses.setRowCount(0);
        report.top(5).forEach(t -> topExpenses.addRow(new Object[]{t.getDate(), t.getCategory(), t.getAmount(), t.getDescription()}));
        total = report.total();
        showTotal();
    }

    /** Shows the total in the chosen currency. Conversion runs off the GUI thread, so the window never freezes. */
    private void showTotal() {
        String code = (String) currencyBox.getSelectedItem();
        String base = "Total expenses: " + total.toPlainString() + " " + BASE;
        if (BASE.equals(code)) {
            totalLabel.setText(base);
            return;
        }
        totalLabel.setText(base + "  ≈  Loading " + code + "…");
        BigDecimal amount = total;
        currency.convertAsync(amount, code).whenComplete((converted, error) -> SwingUtilities.invokeLater(() -> {
            if (amount != total || !code.equals(currencyBox.getSelectedItem())) {
                return; // user changed the report or currency meanwhile
            }
            if (error != null) {
                totalLabel.setText(base);
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                JOptionPane.showMessageDialog(this, cause.getMessage(), "Currency error", JOptionPane.ERROR_MESSAGE);
            } else {
                totalLabel.setText(base + "  ≈  " + converted.toPlainString() + " " + code);
            }
        }));
    }

    private static JSpinner dateSpinner(LocalDate initial) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        spinner.setValue(Dates.toDate(initial));
        return spinner;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JPanel titled(String title, JTable table) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }
}
