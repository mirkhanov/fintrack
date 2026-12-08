package fintrack.ui;

import fintrack.dao.BudgetDao;
import fintrack.exception.InvalidTransactionException;
import fintrack.model.Budget;
import fintrack.model.Category;
import fintrack.model.TransactionType;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

/** "Budgets" tab: monthly limit per expense category; over-budget rows are red. */
class BudgetsPanel extends JPanel {

    private static final Color EXCEEDED_COLOR = new Color(190, 55, 55);

    private final TransactionService service;
    private final BudgetDao budgetDao;
    /** Budgets currently shown, in table row order. */
    private List<Budget> budgets = List.of();
    private final DefaultTableModel model =
            new DefaultTableModel(new String[]{"Month", "Category", "Limit", "Spent", "Remaining"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);

    BudgetsPanel(TransactionService service, BudgetDao budgetDao) {
        super(new BorderLayout(8, 8));
        this.service = service;
        this.budgetDao = budgetDao;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                if (!selected) {
                    Budget b = budgets.get(row);
                    boolean exceeded = b.isExceeded(service.spent(b.getCategory(), b.getMonth()));
                    c.setForeground(exceeded ? EXCEEDED_COLOR : t.getForeground());
                }
                return c;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton add = new JButton("Set budget");
        JButton delete = new JButton("Delete budget");
        add.addActionListener(e -> addBudget());
        delete.addActionListener(e -> deleteSelected());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(delete);
        add(buttons, BorderLayout.SOUTH);
    }

    /** Reloads budgets from the database and recalculates "spent" for each. */
    void refresh() {
        budgets = budgetDao.findAll();
        model.setRowCount(0);
        for (Budget b : budgets) {
            BigDecimal spent = service.spent(b.getCategory(), b.getMonth());
            model.addRow(new Object[]{b.getMonth(), b.getCategory(), b.getLimit(), spent, b.remaining(spent)});
        }
    }

    /** Adds a budget, or replaces the existing one for the same category and month (upsert). */
    private void setBudget(Budget budget) {
        budgetDao.save(budget);
        refresh();
    }

    private void addBudget() {
        JComboBox<Category> category = new JComboBox<>();
        for (Category c : Category.values()) {
            if (c.getType() == TransactionType.EXPENSE) {
                category.addItem(c);
            }
        }
        JTextField month = new JTextField(YearMonth.now().toString(), 10);
        JTextField limit = new JTextField(10);
        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Category"));
        form.add(category);
        form.add(new JLabel("Month (YYYY-MM)"));
        form.add(month);
        form.add(new JLabel("Limit"));
        form.add(limit);

        if (JOptionPane.showConfirmDialog(this, form, "Set budget", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            setBudget(new Budget((Category) category.getSelectedItem(),
                    YearMonth.parse(month.getText().trim()),
                    new BigDecimal(limit.getText().trim().replace(',', '.'))));
        } catch (DateTimeParseException ex) {
            showError("Month must look like 2026-01");
        } catch (NumberFormatException ex) {
            showError("Limit must be a number, e.g. 500000");
        } catch (InvalidTransactionException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a budget first");
            return;
        }
        Budget b = budgets.get(row);
        budgetDao.delete(b.getCategory(), b.getMonth());
        refresh();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid budget", JOptionPane.ERROR_MESSAGE);
    }
}
