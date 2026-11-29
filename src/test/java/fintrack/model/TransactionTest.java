package fintrack.model;

import fintrack.exception.InvalidTransactionException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Test
    void signedAmountDependsOnType() {
        Transaction in = TransactionFactory.create(TransactionType.INCOME, new BigDecimal("100.50"), Category.SALARY, TODAY, "");
        Transaction out = TransactionFactory.create(TransactionType.EXPENSE, new BigDecimal("40"), Category.FOOD, TODAY, null);

        assertEquals(new BigDecimal("100.50"), in.signedAmount());
        assertEquals(new BigDecimal("-40"), out.signedAmount());
        assertEquals("", out.getDescription());
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(InvalidTransactionException.class, () ->
                new Expense(0, BigDecimal.ZERO, Category.FOOD, TODAY, ""));
        assertThrows(InvalidTransactionException.class, () ->
                new Expense(0, new BigDecimal("-5"), Category.FOOD, TODAY, ""));
        assertThrows(InvalidTransactionException.class, () ->
                new Expense(0, new BigDecimal("1.005"), Category.FOOD, TODAY, ""));
        assertThrows(InvalidTransactionException.class, () ->
                new Expense(0, BigDecimal.ONE, Category.SALARY, TODAY, ""));
        assertThrows(InvalidTransactionException.class, () ->
                new Income(0, BigDecimal.ONE, Category.SALARY, TODAY.plusDays(1), ""));
        assertThrows(InvalidTransactionException.class, () ->
                new Income(0, BigDecimal.ONE, Category.SALARY, TODAY, "x".repeat(Transaction.MAX_DESCRIPTION_LENGTH + 1)));
    }

    @Test
    void budgetBoundary() {
        Budget b = new Budget(Category.FOOD, java.time.YearMonth.now(), new BigDecimal("100"));
        assertFalse(b.isExceeded(new BigDecimal("100")));
        assertTrue(b.isExceeded(new BigDecimal("100.01")));
        assertThrows(InvalidTransactionException.class, () ->
                new Budget(Category.SALARY, java.time.YearMonth.now(), BigDecimal.TEN));
    }
}
