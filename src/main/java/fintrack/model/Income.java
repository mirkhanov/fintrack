package fintrack.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Money coming in. */
public class Income extends Transaction {

    public Income(long id, BigDecimal amount, Category category, LocalDate date, String description) {
        super(TransactionType.INCOME, id, amount, category, date, description);
    }

    @Override
    public BigDecimal signedAmount() {
        return getAmount();
    }
}
