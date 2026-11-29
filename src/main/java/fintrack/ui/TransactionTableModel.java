package fintrack.ui;

import fintrack.model.Transaction;
import fintrack.model.TransactionType;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Table model that shows a list of transactions, one per row. */
public class TransactionTableModel extends AbstractTableModel {

    private final String[] columns = {"Date", "Type", "Category", "Amount", "Description"};
    private List<Transaction> transactions = new ArrayList<>();

    /** Replaces all rows and repaints the table. */
    public void setTransactions(List<Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
        fireTableDataChanged();
    }

    /** @return the transaction shown in the given model row */
    public Transaction getTransaction(int row) {
        return transactions.get(row);
    }

    @Override
    public int getRowCount() {
        return transactions.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        Transaction transaction = transactions.get(row);
        return switch (column) {
            case 0 -> transaction.getDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            case 1 -> transaction.getType() == TransactionType.INCOME ? "Income" : "Expense";
            case 2 -> transaction.getCategory();
            case 3 -> transaction.getAmount();
            case 4 -> transaction.getDescription();
            default -> "";
        };
    }
}
