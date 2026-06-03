package test;

import util.FineCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

/**
 * Unit tests for FineCalculator.
 * Covers: within grace, exactly on grace boundary, overdue, negative cases.
 */
class FineCalculatorTest {

    @Test
    @DisplayName("No fine if returned within grace period (7 days)")
    void withinGrace_noFine() {
        LocalDate issue  = LocalDate.of(2026, 1, 1);
        LocalDate ret    = LocalDate.of(2026, 1, 5);  // 4 days
        assertEquals(0.0, FineCalculator.calculateFine(issue, ret), 0.001);
    }

    @Test
    @DisplayName("No fine if returned exactly on grace day (day 7)")
    void exactGrace_noFine() {
        LocalDate issue  = LocalDate.of(2026, 1, 1);
        LocalDate ret    = LocalDate.of(2026, 1, 8);  // 7 days
        assertEquals(0.0, FineCalculator.calculateFine(issue, ret), 0.001);
    }

    @Test
    @DisplayName("Fine accrues after grace period (1 day over)")
    void oneDayOverdue_fine5() {
        LocalDate issue = LocalDate.of(2026, 1, 1);
        LocalDate ret   = LocalDate.of(2026, 1, 9);  // 8 days → 1 overdue
        assertEquals(5.0, FineCalculator.calculateFine(issue, ret), 0.001);
    }

    @Test
    @DisplayName("Fine for 10 days overdue = 50 rupees")
    void tenDaysOverdue_fine50() {
        LocalDate issue = LocalDate.of(2026, 1, 1);
        LocalDate ret   = LocalDate.of(2026, 1, 18); // 17 days → 10 overdue
        assertEquals(50.0, FineCalculator.calculateFine(issue, ret), 0.001);
    }

    @Test
    @DisplayName("Custom rate: ₹10/day for 3 overdue days = ₹30")
    void customRate() {
        LocalDate issue = LocalDate.of(2026, 1, 1);
        LocalDate ret   = LocalDate.of(2026, 1, 11); // 10 days → 3 overdue
        assertEquals(30.0, FineCalculator.calculateFine(issue, ret, 10.0), 0.001);
    }

    @Test
    @DisplayName("No fine if return date is same as issue date")
    void sameDay_noFine() {
        LocalDate d = LocalDate.of(2026, 6, 15);
        assertEquals(0.0, FineCalculator.calculateFine(d, d), 0.001);
    }

    @Test
    @DisplayName("formatFine returns '—' for zero fine")
    void formatFine_zero() {
        assertEquals("—", FineCalculator.formatFine(0));
    }

    @Test
    @DisplayName("formatFine returns '₹5.00' for fine of 5")
    void formatFine_nonZero() {
        assertEquals("₹5.00", FineCalculator.formatFine(5));
    }

    @Test
    @DisplayName("isOverdue returns false within grace period")
    void isOverdue_withinGrace() {
        assertFalse(FineCalculator.isOverdue(LocalDate.now().minusDays(3), LocalDate.now()));
    }

    @Test
    @DisplayName("isOverdue returns true past grace period")
    void isOverdue_pastGrace() {
        assertTrue(FineCalculator.isOverdue(LocalDate.now().minusDays(10), LocalDate.now()));
    }
}
