package fintrack.model;

import fintrack.exception.InvalidTransactionException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Base class for every money movement. Validates its own data, so an invalid
 * Transaction object can never exist.
 * Subclasses decide how the amount affects the balance ({@link #signedAmount()}).
 */
public abstract class Transaction {

    public static final int MAX_DESCRIPTION_LENGTH = 200;

    /** 0 means "not saved yet"; the DAO assigns the real id after insert. */
    private long id;
    private final TransactionType type;
    private final BigDecimal amount;
    private final Category category;
    private final LocalDate date;
    private final String description;

    protected Transaction(TransactionType type, long id, BigDecimal amount, Category category, LocalDate date, String description) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidTransactionException("Amount must be greater than zero");
        }
        if (amount.scale() > 2) {
            throw new InvalidTransactionException("Amount can have at most 2 decimal places");
        }
        if (category == null) {
            throw new InvalidTransactionException("Category is required");
        }
        if (category.getType() != type) {
            throw new InvalidTransactionException(
                    "Category '" + category + "' cannot be used for " + type.name().toLowerCase());
        }
        if (date == null) {
            throw new InvalidTransactionException("Date is required");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidTransactionException("Date cannot be in the future");
        }
        String desc = description == null ? "" : description.strip();
        if (desc.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidTransactionException(
                    "Description is too long (max " + MAX_DESCRIPTION_LENGTH + " characters)");
        }
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = desc;
    }

    /** @return INCOME or EXPENSE, fixed per subclass */
    public final TransactionType getType() {
        return type;
    }

    /** @return amount with sign applied: positive increases the balance, negative decreases it */
    public abstract BigDecimal signedAmount();

    public long getId() {
        return id;
    }

    /** Called by the DAO once the row is inserted. */
    public void setId(long id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Category getCategory() {
        return category;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction other)) return false;
        return id != 0 && id == other.id && getType() == other.getType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, getType());
    }

    @Override
    public String toString() {
        return getType() + " " + date + " " + category + " " + amount + " " + description;
    }
}
