package fintrack.ui;

import fintrack.model.Transaction;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TransactionTableModel extends AbstractTableModel {

    private final String[] columns = {"Date", "Type", "Category", "Amount", "Description"};
    private List<Transaction> transactions = new ArrayList<>();

    public void setTransactions(List<Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
        fireTableDataChanged();
    }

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
            case 1 -> transaction.getType() == fintrack.model.TransactionType.INCOME ? "Income" : "Expense";
            case 2 -> transaction.getCategory();
            case 3 -> transaction.getAmount();
            case 4 -> transaction.getDescription();
            default -> "";
        };
    }
}
