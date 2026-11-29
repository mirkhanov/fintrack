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

    // ---------- Part 1: changes (each one notifies listeners) ----------

    /** Saves a new transaction and returns it with its generated id. */
    public Transaction add(Transaction transaction) {
        // TODO 1. null → throw new InvalidTransactionException("Transaction is required")
        // TODO 2. save through repository, remember the result
        // TODO 3. notifyListeners()
        // TODO 4. return the saved transaction
        throw new UnsupportedOperationException("TODO");
    }

    /** Updates an existing transaction. */
    public void update(Transaction transaction) {
        // TODO 1. null → InvalidTransactionException
        // TODO 2. getId() == 0 means never saved → InvalidTransactionException("Cannot update a transaction that was never saved")
        // TODO 3. repository.update(...), then notifyListeners()
        throw new UnsupportedOperationException("TODO");
    }

    /** Deletes a transaction by id. */
    public void delete(long id) {
        // TODO repository.delete(...), then notifyListeners()
        throw new UnsupportedOperationException("TODO");
    }

    // ---------- Part 2: queries (streams) ----------

    /** @return all transactions, newest first */
    public List<Transaction> findAll() {
        // TODO repository.findAll().stream().sorted(NEWEST_FIRST).toList()
        throw new UnsupportedOperationException("TODO");
    }

    /** @return transactions of one month, newest first */
    public List<Transaction> findByMonth(YearMonth month) {
        Objects.requireNonNull(month, "month");
        // TODO stream over findAll(), keep only t where YearMonth.from(t.getDate()).equals(month)
        throw new UnsupportedOperationException("TODO");
    }

    // ---------- Part 3: calculations (streams + BigDecimal) ----------

    /** @return total income minus total expenses over all time */
    public BigDecimal balance() {
        // TODO stream → map(Transaction::signedAmount) → reduce(BigDecimal.ZERO, BigDecimal::add)
        throw new UnsupportedOperationException("TODO");
    }

    /** @return how much was spent in one expense category during one month (positive number) */
    public BigDecimal spent(Category category, YearMonth month) {
        Objects.requireNonNull(category, "category");
        // TODO 1. category.getType() != TransactionType.EXPENSE → InvalidTransactionException
        // TODO 2. findByMonth(month) → filter same category → map(getAmount) → reduce like in balance()
        throw new UnsupportedOperationException("TODO");
    }

    // ---------- Part 4: Observer ----------

    public void addListener(DataChangeListener listener) {
        // TODO add to listeners (reject null with Objects.requireNonNull)
        throw new UnsupportedOperationException("TODO");
    }

    public void removeListener(DataChangeListener listener) {
        // TODO remove from listeners
        throw new UnsupportedOperationException("TODO");
    }

    private void notifyListeners() {
        // TODO call onDataChanged() on every listener (hint: listeners.forEach(...))
        throw new UnsupportedOperationException("TODO");
    }
}
