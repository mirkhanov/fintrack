package fintrack.service;

import fintrack.model.Category;
import fintrack.model.Transaction;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Immutable result of {@link ReportBuilder}: totals over an already filtered list of transactions. */
public class Report {

    private final List<Transaction> transactions;

    Report(List<Transaction> transactions) {
        this.transactions = List.copyOf(transactions);
    }

    public List<Transaction> transactions() {
        return transactions;
    }

    /** Sum of amounts per category (categories without transactions are absent). */
    public Map<Category, BigDecimal> totalByCategory() {
        return transactions.stream().collect(Collectors.groupingBy(Transaction::getCategory,
                () -> new EnumMap<>(Category.class),
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
    }

    /** Sum of amounts per month, oldest month first. */
    public SortedMap<YearMonth, BigDecimal> totalByMonth() {
        return transactions.stream().collect(Collectors.groupingBy(t -> YearMonth.from(t.getDate()),
                TreeMap::new,
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
    }

    /** @return the {@code n} biggest transactions by amount */
    public List<Transaction> top(int n) {
        return transactions.stream()
                .sorted(Comparator.comparing(Transaction::getAmount).reversed())
                .limit(n)
                .toList();
    }

    /** Sum of amounts (always positive). */
    public BigDecimal total() {
        return transactions.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Incomes minus expenses. */
    public BigDecimal balance() {
        return transactions.stream().map(Transaction::signedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
