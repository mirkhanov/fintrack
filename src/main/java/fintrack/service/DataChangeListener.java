package fintrack.service;

/**
 * Observer pattern: anything that must react to data changes (tables, balance label)
 * subscribes via {@link TransactionService#addListener(DataChangeListener)}.
 */
@FunctionalInterface
public interface DataChangeListener {

    /** Called after a transaction was added, updated or deleted. */
    void onDataChanged();
}
