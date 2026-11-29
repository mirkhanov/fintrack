package fintrack.ui;

import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionType;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** "Reports" tab: expenses per category and top 5 expenses for a chosen period. */
class ReportsPanel extends JPanel {

    private final TransactionService service;
    private final JSpinner fromSpinner = dateSpinner(LocalDate.now().withDayOfMonth(1));
    private final JSpinner toSpinner = dateSpinner(LocalDate.now());
    private final DefaultTableModel byCategory = readOnlyModel("Category", "Total");
    private final DefaultTableModel topExpenses = readOnlyModel("Date", "Category", "Amount", "Description");

    ReportsPanel(TransactionService service) {
        super(new BorderLayout(8, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton build = new JButton("Build report");
        build.addActionListener(e -> buildReport());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("From:"));
        top.add(fromSpinner);
        top.add(new JLabel("To:"));
        top.add(toSpinner);
        top.add(build);
        add(top, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, 12, 0));
        tables.add(titled("Expenses by category", new JTable(byCategory)));
        tables.add(titled("Top 5 expenses", new JTable(topExpenses)));
        add(tables, BorderLayout.CENTER);
    }

    // TODO replace the calculations below with ReportBuilder (#3)
    private void buildReport() {
        LocalDate from = Dates.toLocalDate((Date) fromSpinner.getValue());
        LocalDate to = Dates.toLocalDate((Date) toSpinner.getValue());
        if (from.isAfter(to)) {
            JOptionPane.showMessageDialog(this, "Start date must not be after end date",
                    "Invalid period", JOptionPane.ERROR_MESSAGE);
            return;
        }
        List<Transaction> expenses = service.findAll().stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .filter(t -> !t.getDate().isBefore(from) && !t.getDate().isAfter(to))
                .toList();

        Map<Category, BigDecimal> totals = expenses.stream().collect(Collectors.groupingBy(
                Transaction::getCategory, () -> new EnumMap<>(Category.class),
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
        byCategory.setRowCount(0);
        totals.forEach((category, total) -> byCategory.addRow(new Object[]{category, total}));

        topExpenses.setRowCount(0);
        expenses.stream()
                .sorted(Comparator.comparing(Transaction::getAmount).reversed())
                .limit(5)
                .forEach(t -> topExpenses.addRow(new Object[]{t.getDate(), t.getCategory(), t.getAmount(), t.getDescription()}));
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
