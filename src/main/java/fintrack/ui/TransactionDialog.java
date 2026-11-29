package fintrack.ui;

import fintrack.exception.InvalidTransactionException;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Modal form to add or edit a transaction.
 * On invalid input it shows the error and stays open, so the user does not lose what was typed.
 * After closing, {@link #getResult()} returns the new transaction or {@code null} if cancelled.
 */
public class TransactionDialog extends JDialog {

    private final JComboBox<TransactionType> typeBox = new JComboBox<>(TransactionType.values());
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JTextField amountField = new JTextField(15);
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JTextField descriptionField = new JTextField(15);
    private Transaction result;

    /**
     * @param owner       parent window
     * @param transaction transaction to edit, or {@code null} to add a new one
     */
    public TransactionDialog(Window owner, Transaction transaction) {
        super(owner, transaction == null ? "Add transaction" : "Edit transaction", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        dateSpinner.setValue(new Date());

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBorder(BorderFactory.createEmptyBorder(15, 15, 10, 15));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        addField(fields, c, "Type", typeBox);
        addField(fields, c, "Category", categoryBox);
        addField(fields, c, "Amount", amountField);
        addField(fields, c, "Date", dateSpinner);
        addField(fields, c, "Description", descriptionField);

        typeBox.addActionListener(e -> updateCategories());
        updateCategories();

        if (transaction != null) {
            typeBox.setSelectedItem(transaction.getType());
            categoryBox.setSelectedItem(transaction.getCategory());
            amountField.setText(transaction.getAmount().toPlainString());
            dateSpinner.setValue(Dates.toDate(transaction.getDate()));
            descriptionField.setText(transaction.getDescription());
        }

        JButton save = new JButton("Save");
        JButton cancel = new JButton("Cancel");
        save.addActionListener(e -> saveTransaction(transaction));
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);

        add(fields, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void addField(JPanel panel, GridBagConstraints c, String label, JComponent component) {
        c.gridx = 0;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
        c.gridy++;
    }

    private void updateCategories() {
        TransactionType type = (TransactionType) typeBox.getSelectedItem();
        categoryBox.removeAllItems();
        for (Category category : Category.values()) {
            if (category.getType() == type) {
                categoryBox.addItem(category);
            }
        }
    }

    private void saveTransaction(Transaction oldTransaction) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            showError("Amount must be a number, e.g. 125.50");
            return;
        }
        try {
            result = TransactionFactory.create((TransactionType) typeBox.getSelectedItem(),
                    oldTransaction == null ? 0 : oldTransaction.getId(), amount,
                    (Category) categoryBox.getSelectedItem(), Dates.toLocalDate((Date) dateSpinner.getValue()),
                    descriptionField.getText());
            dispose();
        } catch (InvalidTransactionException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid transaction", JOptionPane.ERROR_MESSAGE);
    }

    /** @return the created/edited transaction, or {@code null} if the dialog was cancelled */
    public Transaction getResult() {
        return result;
    }
}
