package fintrack.service;

import fintrack.model.Category;
import fintrack.model.Transaction;
import fintrack.model.TransactionFactory;
import fintrack.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportBuilderTest {

    private static Transaction tx(TransactionType type, String amount, Category c, String date) {
        return TransactionFactory.create(type, new BigDecimal(amount), c, LocalDate.parse(date), "");
    }

    private final List<Transaction> data = List.of(
            tx(TransactionType.INCOME, "1000", Category.SALARY, "2026-10-31"),
            tx(TransactionType.EXPENSE, "100", Category.FOOD, "2026-11-01"),
            tx(TransactionType.EXPENSE, "50", Category.FOOD, "2026-11-15"),
            tx(TransactionType.EXPENSE, "300", Category.RENT, "2026-11-30"),
            tx(TransactionType.EXPENSE, "70", Category.TRANSPORT, "2026-12-01"));

    @Test
    void emptyListGivesZeros() {
        Report r = new ReportBuilder(List.of()).build();
        assertEquals(BigDecimal.ZERO, r.total());
        assertEquals(BigDecimal.ZERO, r.balance());
        assertTrue(r.totalByCategory().isEmpty());
        assertTrue(r.top(5).isEmpty());
    }

    @Test
    void singleItem() {
        Report r = new ReportBuilder(List.of(data.get(1))).build();
        assertEquals(new BigDecimal("100"), r.total());
        assertEquals(new BigDecimal("-100"), r.balance());
        assertEquals(1, r.top(5).size());
    }

    @Test
    void dateBoundariesAreInclusive() {
        Report r = new ReportBuilder(data).from(LocalDate.of(2026, 11, 1)).to(LocalDate.of(2026, 11, 30))
                .type(TransactionType.EXPENSE).build();

        assertEquals(3, r.transactions().size());
        assertEquals(new BigDecimal("450"), r.total());
        assertEquals(new BigDecimal("150"), r.totalByCategory().get(Category.FOOD));
        assertEquals(Category.RENT, r.top(1).get(0).getCategory());
    }

    @Test
    void totalsByMonthAreSortedAndBalanceCountsIncome() {
        Report r = new ReportBuilder(data).build();
        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)),
                List.copyOf(r.totalByMonth().keySet()));
        assertEquals(new BigDecimal("480"), r.balance());
    }

    @Test
    void fromAfterToIsRejected() {
        ReportBuilder b = new ReportBuilder(data).from(LocalDate.of(2026, 12, 1)).to(LocalDate.of(2026, 11, 1));
        assertThrows(IllegalArgumentException.class, b::build);
    }
}
