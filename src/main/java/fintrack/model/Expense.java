package fintrack.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Money going out. */
public class Expense extends Transaction {

    public Expense(long id, BigDecimal amount, Category category, LocalDate date, String description) {
        super(TransactionType.EXPENSE, id, amount, category, date, description);
    }

    @Override
    public BigDecimal signedAmount() {
        return getAmount().negate();
    }
}
