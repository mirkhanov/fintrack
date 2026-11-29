package fintrack.dao;

import fintrack.exception.DataAccessException;
import fintrack.model.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps transactions in memory (lost on exit).
 * Temporary: Main switches to the SQLite TransactionDao once #2 is merged.
 */
public class InMemoryTransactionRepository implements Repository<Transaction> {

    private final Map<Long, Transaction> data = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Transaction save(Transaction transaction) {
        transaction.setId(nextId++);
        data.put(transaction.getId(), transaction);
        return transaction;
    }

    @Override
    public void update(Transaction transaction) {
        if (!data.containsKey(transaction.getId())) {
            throw new DataAccessException("Transaction " + transaction.getId() + " not found", null);
        }
        data.put(transaction.getId(), transaction);
    }

    @Override
    public void delete(long id) {
        if (data.remove(id) == null) {
            throw new DataAccessException("Transaction " + id + " not found", null);
        }
    }

    @Override
    public Optional<Transaction> findById(long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(data.values());
    }
}
