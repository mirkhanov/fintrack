package fintrack.ui;

import fintrack.model.Transaction;
import fintrack.model.TransactionType;
import fintrack.service.TransactionService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.YearMonth;
import java.util.List;

/** "Transactions" tab: table filtered by month and type, with Add / Edit / Delete. */
class TransactionsPanel extends JPanel {

    private static final String ALL = "All";
    private static final Color INCOME_COLOR = new Color(35, 145, 75);
    private static final Color EXPENSE_COLOR = new Color(190, 65, 65);

    private final TransactionService service;
    private final TransactionTableModel model = new TransactionTableModel();
    private final JTable table = new JTable(model);
    private final JComboBox<String> monthFilter = new JComboBox<>();
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{ALL, "Income", "Expense"});

    TransactionsPanel(TransactionService service) {
        super(new BorderLayout(8, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        add(createFilters(), BorderLayout.NORTH);
        add(createTable(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);
    }

    /** Reloads rows from the service using the current filters. */
    void refresh() {
        String month = (String) monthFilter.getSelectedItem();
        List<Transaction> list = ALL.equals(month) ? service.findAll() : service.findByMonth(YearMonth.parse(month));
        TransactionType type = selectedType();
        model.setTransactions(type == null ? list : list.stream().filter(t -> t.getType() == type).toList());
    }

    private JPanel createFilters() {
        monthFilter.addItem(ALL);
        for (int i = 0; i < 24; i++) {
            monthFilter.addItem(YearMonth.now().minusMonths(i).toString());
        }
        monthFilter.addActionListener(e -> refresh());
        typeFilter.addActionListener(e -> refresh());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("Month:"));
        filters.add(monthFilter);
        filters.add(new JLabel("Type:"));
        filters.add(typeFilter);
        return filters;
    }

    private JScrollPane createTable() {
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // amount column: green for income, red for expense
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                if (!selected) {
                    boolean income = model.getTransaction(t.convertRowIndexToModel(row)).getType() == TransactionType.INCOME;
                    c.setForeground(column == 3 ? (income ? INCOME_COLOR : EXPENSE_COLOR) : t.getForeground());
                }
                return c;
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelected();
                }
            }
        });
        return new JScrollPane(table);
    }

    private JPanel createButtons() {
        JButton add = new JButton("Add");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        add.addActionListener(e -> addNew());
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);
        return buttons;
    }

    private void addNew() {
        Transaction created = showDialog(null);
        if (created != null) {
            service.add(created); // listeners (MainFrame) refresh the UI
        }
    }

    private void editSelected() {
        Transaction selected = selected();
        if (selected == null) {
            return;
        }
        Transaction edited = showDialog(selected);
        if (edited != null) {
            service.update(edited);
        }
    }

    private void deleteSelected() {
        Transaction selected = selected();
        if (selected == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete selected transaction?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            service.delete(selected.getId());
        }
    }

    private Transaction showDialog(Transaction toEdit) {
        TransactionDialog dialog = new TransactionDialog(SwingUtilities.getWindowAncestor(this), toEdit);
        dialog.setVisible(true); // modal: blocks until closed
        return dialog.getResult();
    }

    /** @return selected transaction, or null (with a hint) when nothing is selected */
    private Transaction selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a transaction first");
            return null;
        }
        return model.getTransaction(table.convertRowIndexToModel(row));
    }

    private TransactionType selectedType() {
        return switch ((String) typeFilter.getSelectedItem()) {
            case "Income" -> TransactionType.INCOME;
            case "Expense" -> TransactionType.EXPENSE;
            default -> null;
        };
    }
}
