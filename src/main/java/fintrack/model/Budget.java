package fintrack.model;

import fintrack.exception.InvalidTransactionException;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Monthly spending limit for one expense category. */
public class Budget {

    private final Category category;
    private final YearMonth month;
    private final BigDecimal limit;

    public Budget(Category category, YearMonth month, BigDecimal limit) {
        if (category == null || category.getType() != TransactionType.EXPENSE) {
            throw new InvalidTransactionException("Budget needs an expense category");
        }
        if (month == null) {
            throw new InvalidTransactionException("Budget month is required");
        }
        if (limit == null || limit.signum() <= 0) {
            throw new InvalidTransactionException("Budget limit must be greater than zero");
        }
        this.category = category;
        this.month = month;
        this.limit = limit;
    }

    /** @param spent total spent in this category and month (positive number) */
    public boolean isExceeded(BigDecimal spent) {
        return spent.compareTo(limit) > 0;
    }

    /** @return how much is left; negative when over budget */
    public BigDecimal remaining(BigDecimal spent) {
        return limit.subtract(spent);
    }

    public Category getCategory() {
        return category;
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getLimit() {
        return limit;
    }
}
