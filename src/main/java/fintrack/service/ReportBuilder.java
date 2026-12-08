package fintrack.service;

import fintrack.model.Transaction;
import fintrack.model.TransactionType;

import java.time.LocalDate;
import java.util.List;

/**
 * Builder for {@link Report}. All filters are optional and inclusive:
 * <pre>new ReportBuilder(list).from(start).to(end).type(TransactionType.EXPENSE).build()</pre>
 */
public class ReportBuilder {

    private final List<Transaction> transactions;
    private LocalDate from;
    private LocalDate to;
    private TransactionType type;

    public ReportBuilder(List<Transaction> transactions) {
        this.transactions = List.copyOf(transactions);
    }

    /** Keep transactions on or after this date. */
    public ReportBuilder from(LocalDate from) {
        this.from = from;
        return this;
    }

    /** Keep transactions on or before this date. */
    public ReportBuilder to(LocalDate to) {
        this.to = to;
        return this;
    }

    /** Keep only incomes or only expenses; {@code null} keeps both. */
    public ReportBuilder type(TransactionType type) {
        this.type = type;
        return this;
    }

    /** @throws IllegalArgumentException if {@code from} is after {@code to} */
    public Report build() {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
        return new Report(transactions.stream()
                .filter(t -> from == null || !t.getDate().isBefore(from))
                .filter(t -> to == null || !t.getDate().isAfter(to))
                .filter(t -> type == null || t.getType() == type)
                .toList());
    }
}
