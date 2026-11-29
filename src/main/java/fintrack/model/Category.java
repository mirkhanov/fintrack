package fintrack.model;

/** Transaction category. Each category belongs to exactly one {@link TransactionType}. */
public enum Category {
    SALARY(TransactionType.INCOME, "Salary"),
    SCHOLARSHIP(TransactionType.INCOME, "Scholarship"),
    GIFT(TransactionType.INCOME, "Gift"),
    OTHER_INCOME(TransactionType.INCOME, "Other income"),

    FOOD(TransactionType.EXPENSE, "Food"),
    TRANSPORT(TransactionType.EXPENSE, "Transport"),
    RENT(TransactionType.EXPENSE, "Rent"),
    ENTERTAINMENT(TransactionType.EXPENSE, "Entertainment"),
    HEALTH(TransactionType.EXPENSE, "Health"),
    EDUCATION(TransactionType.EXPENSE, "Education"),
    OTHER_EXPENSE(TransactionType.EXPENSE, "Other expense");

    private final TransactionType type;
    private final String displayName;

    Category(TransactionType type, String displayName) {
        this.type = type;
        this.displayName = displayName;
    }

    public TransactionType getType() {
        return type;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
