package fintrack.service;

import fintrack.dao.Repository;
import fintrack.exception.InvalidTransactionException;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionType;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Single entry point the GUI uses for transactions.
 * <p>
 * Depends on the {@link Repository} interface, not on a concrete DAO (Dependency Inversion),
 * so it works with the SQLite DAO in the app and with an in-memory fake in tests.
 * Notifies subscribed {@link DataChangeListener}s after every successful change (Observer).
 */
public class TransactionService {

    /** Newest first; same date → most recently added (bigger id) first. */
    private static final Comparator<Transaction> NEWEST_FIRST =
            Comparator.comparing(Transaction::getDate)
                    .thenComparingLong(Transaction::getId)
                    .reversed();

    private final Repository<Transaction> repository;
    /** Thread-safe list: listeners may be added from the GUI thread while a background task notifies. */
    private final List<DataChangeListener> listeners = new CopyOnWriteArrayList<>();

    public TransactionService(Repository<Transaction> repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    // ---------- changes (each one notifies listeners) ----------

    /** Saves a new transaction and returns it with its generated id. */
    public Transaction add(Transaction transaction) {
        requireTransaction(transaction);
        Transaction saved = repository.save(transaction);
        notifyListeners();
        return saved;
    }

    /** Updates an existing transaction. */
    public void update(Transaction transaction) {
        requireTransaction(transaction);
        if (transaction.getId() == 0) {
            throw new InvalidTransactionException("Cannot update a transaction that was never saved");
        }
        repository.update(transaction);
        notifyListeners();
    }

    /** Deletes a transaction by id. */
    public void delete(long id) {
        repository.delete(id);
        notifyListeners();
    }

    // ---------- queries ----------

    /** @return all transactions, newest first */
    public List<Transaction> findAll() {
        return repository.findAll().stream()
                .sorted(NEWEST_FIRST)
                .toList();
    }

    /** @return transactions of one month, newest first */
    public List<Transaction> findByMonth(YearMonth month) {
        Objects.requireNonNull(month, "month");
        return findAll().stream()
                .filter(t -> YearMonth.from(t.getDate()).equals(month))
                .toList();
    }

    // ---------- calculations ----------

    /** @return total income minus total expenses over all time */
    public BigDecimal balance() {
        return repository.findAll().stream()
                .map(Transaction::signedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** @return how much was spent in one expense category during one month (positive number) */
    public BigDecimal spent(Category category, YearMonth month) {
        Objects.requireNonNull(category, "category");
        if (category.getType() != TransactionType.EXPENSE) {
            throw new InvalidTransactionException("'" + category + "' is not an expense category");
        }
        return findByMonth(month).stream()
                .filter(t -> t.getCategory() == category)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------- Observer ----------

    public void addListener(DataChangeListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeListener(DataChangeListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        listeners.forEach(DataChangeListener::onDataChanged);
    }

    private static void requireTransaction(Transaction transaction) {
        if (transaction == null) {
            throw new InvalidTransactionException("Transaction is required");
        }
    }
}
