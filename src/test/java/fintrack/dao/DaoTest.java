package fintrack.dao;

import fintrack.exception.DataAccessException;
import fintrack.model.Budget;
import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Runs against a fresh in-memory SQLite database for every test. */
class DaoTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 11);

    private TransactionDao transactions;
    private BudgetDao budgets;

    @BeforeEach
    void setUp() {
        DatabaseManager.init("jdbc:sqlite::memory:");
        transactions = new TransactionDao(DatabaseManager.getInstance());
        budgets = new BudgetDao(DatabaseManager.getInstance());
    }

    @AfterEach
    void tearDown() {
        DatabaseManager.getInstance().close();
    }

    private static Transaction expense(String amount, LocalDate date) {
        return TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal(amount), Category.FOOD, date, "Lunch");
    }

    @Test
    void saveAndFindByIdKeepsExactAmount() {
        Transaction saved = transactions.save(expense("100.50", LocalDate.of(2026, 11, 3)));

        assertTrue(saved.getId() > 0);
        Transaction loaded = transactions.findById(saved.getId()).orElseThrow();
        assertEquals("100.50", loaded.getAmount().toPlainString());
        assertEquals(Category.FOOD, loaded.getCategory());
        assertEquals(LocalDate.of(2026, 11, 3), loaded.getDate());
        assertEquals("Lunch", loaded.getDescription());
        assertEquals(TransactionType.EXPENSE, loaded.getType());
    }

    @Test
    void findAllReturnsNewestFirst() {
        transactions.save(expense("1", LocalDate.of(2026, 11, 1)));
        transactions.save(expense("2", LocalDate.of(2026, 11, 20)));

        List<Transaction> all = transactions.findAll();
        assertEquals(List.of("2", "1"), all.stream().map(t -> t.getAmount().toPlainString()).toList());
    }

    @Test
    void updateChangesStoredRow() {
        Transaction saved = transactions.save(expense("10", LocalDate.of(2026, 11, 1)));
        Transaction edited = TransactionFactory.create(TransactionType.INCOME, saved.getId(),
                new BigDecimal("999.99"), Category.SALARY, LocalDate.of(2026, 11, 2), "Bonus");

        transactions.update(edited);

        Transaction loaded = transactions.findById(saved.getId()).orElseThrow();
        assertEquals(TransactionType.INCOME, loaded.getType());
        assertEquals(new BigDecimal("999.99"), loaded.getAmount());
    }

    @Test
    void deleteRemovesRow() {
        Transaction saved = transactions.save(expense("10", LocalDate.of(2026, 11, 1)));
        transactions.delete(saved.getId());
        assertTrue(transactions.findById(saved.getId()).isEmpty());
    }

    @Test
    void missingIdThrows() {
        assertThrows(DataAccessException.class, () -> transactions.delete(42));
        Transaction ghost = TransactionFactory.create(TransactionType.EXPENSE, 42, BigDecimal.ONE,
                Category.FOOD, LocalDate.of(2026, 11, 1), "");
        assertThrows(DataAccessException.class, () -> transactions.update(ghost));
    }

    @Test
    void budgetUpsertOverwritesLimit() {
        budgets.save(new Budget(Category.FOOD, MONTH, new BigDecimal("500000")));
        budgets.save(new Budget(Category.FOOD, MONTH, new BigDecimal("750000.50")));

        assertEquals(1, budgets.findByMonth(MONTH).size());
        assertEquals(new BigDecimal("750000.50"), budgets.find(Category.FOOD, MONTH).orElseThrow().getLimit());
    }

    @Test
    void budgetDeleteAndFindAll() {
        budgets.save(new Budget(Category.FOOD, MONTH, new BigDecimal("100")));
        budgets.save(new Budget(Category.RENT, MONTH.plusMonths(1), new BigDecimal("200")));
        assertEquals(MONTH.plusMonths(1), budgets.findAll().get(0).getMonth());

        budgets.delete(Category.FOOD, MONTH);
        assertTrue(budgets.find(Category.FOOD, MONTH).isEmpty());
        assertEquals(1, budgets.findAll().size());
    }
}
