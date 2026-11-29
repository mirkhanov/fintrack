package fintrack.model;

import fintrack.exception.InvalidTransactionException;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Factory pattern: builds the right Transaction subclass from a type.
 * Used by the DAO (rows from the DB), CSV import and the GUI form,
 * so none of them need an if/else on the type.
 */
public final class TransactionFactory {

    private TransactionFactory() {
    }

    public static Transaction create(TransactionType type, long id, BigDecimal amount,
                                     Category category, LocalDate date, String description) {
        if (type == null) {
            throw new InvalidTransactionException("Transaction type is required");
        }
        return switch (type) {
            case INCOME -> new Income(id, amount, category, date, description);
            case EXPENSE -> new Expense(id, amount, category, date, description);
        };
    }

    /** Convenience for a new, not-yet-saved transaction. */
    public static Transaction create(TransactionType type, BigDecimal amount,
                                     Category category, LocalDate date, String description) {
        return create(type, 0, amount, category, date, description);
    }
}
