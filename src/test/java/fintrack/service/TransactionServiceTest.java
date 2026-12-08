package fintrack.service;

import fintrack.dao.Repository;
import fintrack.exception.InvalidTransactionException;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TransactionServiceTest {

    /** Fake DAO: keeps data in a HashMap, so tests need no database. */
    static class InMemoryRepository implements Repository<Transaction> {
        private final Map<Long, Transaction> data = new HashMap<>();
        private long nextId = 1;

        @Override
        public Transaction save(Transaction t) {
            t.setId(nextId++);
            data.put(t.getId(), t);
            return t;
        }

        @Override
        public void update(Transaction t) {
            data.put(t.getId(), t);
        }

        @Override
        public void delete(long id) {
            data.remove(id);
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

    private static final YearMonth JAN = YearMonth.of(2026, 1);

    private TransactionService service;
    private AtomicInteger notifications;

    @BeforeEach
    void setUp() {
        service = new TransactionService(new InMemoryRepository());
        notifications = new AtomicInteger();
        service.addListener(notifications::incrementAndGet);
    }

    private static Transaction expense(String amount, Category c, LocalDate date) {
        return TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal(amount), c, date, "");
    }

    private static Transaction income(String amount, LocalDate date) {
        return TransactionFactory.create(TransactionType.INCOME, new BigDecimal(amount), Category.SALARY, date, "");
    }

    @Test
    void addAssignsIdAndNotifies() {
        Transaction saved = service.add(income("1000", JAN.atDay(5)));

        assertNotEquals(0, saved.getId());
        assertEquals(1, notifications.get());
    }

    @Test
    void updateAndDeleteNotify() {
        Transaction t = service.add(income("1000", JAN.atDay(5)));
        service.update(t);
        service.delete(t.getId());

        assertEquals(3, notifications.get());
        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void updateOfUnsavedTransactionIsRejected() {
        assertThrows(InvalidTransactionException.class,
                () -> service.update(income("1", JAN.atDay(1))));
        assertThrows(InvalidTransactionException.class, () -> service.add(null));
        assertEquals(0, notifications.get());
    }

    @Test
    void removedListenerIsNotCalled() {
        DataChangeListener extra = () -> fail("removed listener was called");
        service.addListener(extra);
        service.removeListener(extra);

        service.add(income("1", JAN.atDay(1)));
    }

    @Test
    void balanceIsIncomeMinusExpenses() {
        assertEquals(BigDecimal.ZERO, service.balance());

        service.add(income("1000.50", JAN.atDay(1)));
        service.add(expense("200.25", Category.FOOD, JAN.atDay(2)));

        assertEquals(new BigDecimal("800.25"), service.balance());
    }

    @Test
    void findAllIsNewestFirst() {
        Transaction older = service.add(income("1", JAN.atDay(1)));
        Transaction newer = service.add(income("2", JAN.atDay(20)));
        Transaction sameDayLater = service.add(income("3", JAN.atDay(20)));

        assertEquals(List.of(sameDayLater, newer, older), service.findAll());
    }

    @Test
    void spentCountsOnlyThatCategoryAndMonthIncludingBoundaries() {
        service.add(expense("10", Category.FOOD, JAN.atDay(1)));          // first day — counted
        service.add(expense("20", Category.FOOD, JAN.atEndOfMonth()));    // last day — counted
        service.add(expense("40", Category.FOOD, JAN.minusMonths(1).atEndOfMonth())); // Dec 31 — not
        service.add(expense("80", Category.FOOD, JAN.plusMonths(1).atDay(1)));        // Feb 1 — not
        service.add(expense("160", Category.TRANSPORT, JAN.atDay(15)));   // other category — not

        assertEquals(new BigDecimal("30"), service.spent(Category.FOOD, JAN));
        assertEquals(2, service.findByMonth(JAN).stream().filter(t -> t.getCategory() == Category.FOOD).count());
        assertThrows(InvalidTransactionException.class, () -> service.spent(Category.SALARY, JAN));
    }
}
