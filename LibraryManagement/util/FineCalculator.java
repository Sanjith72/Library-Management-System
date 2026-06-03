package util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * FineCalculator — computes overdue fines for late book returns.
 *
 * Purpose  : Encapsulates the fine-calculation business rule so that it
 *            can be changed in one place and reused across the system.
 *
 * Methods  :
 *   - calculateFine(issueDate, returnDate, graceDays, ratePerDay) → double
 *   - calculateFine(issueDate, returnDate)                        → double (defaults)
 *   - getDaysOverdue(issueDate, returnDate, graceDays)            → long
 *   - formatFine(double fine)                                     → String (₹)
 *
 * Fine Rules (default values):
 *   • Grace period : 7 days from issue date (no fine if returned within 7 days)
 *   • Rate         : ₹5.00 per overdue day
 *
 * Role in System : Called by LibraryService.returnBook() to compute the fine
 *                  that is stored in the Transaction record.
 */
public class FineCalculator {

    /** Default number of free borrowing days before a fine starts. */
    public static final int    DEFAULT_GRACE_DAYS     = 7;

    /** Default fine amount in INR per overdue day. */
    public static final double DEFAULT_RATE_PER_DAY   = 5.0;

    private FineCalculator() { /* utility class — no instantiation */ }

    /**
     * Calculates the overdue fine using custom grace period and rate.
     *
     * @param issueDate   the date the book was issued
     * @param returnDate  the date the book is being returned
     * @param graceDays   number of days allowed before fine kicks in
     * @param ratePerDay  fine amount (INR) per day overdue
     * @return            fine amount in INR  (0.0 if not overdue)
     */
    public static double calculateFine(LocalDate issueDate, LocalDate returnDate,
                                       int graceDays, double ratePerDay) {
        if (issueDate == null || returnDate == null) return 0.0;

        LocalDate dueDate = issueDate.plusDays(graceDays);

        if (!returnDate.isAfter(dueDate)) {
            return 0.0; // returned on time — no fine
        }

        long daysOverdue = ChronoUnit.DAYS.between(dueDate, returnDate);
        return daysOverdue * ratePerDay;
    }

    /**
     * Calculates the overdue fine using the default grace period (7 days)
     * and default rate (₹5/day).
     *
     * @param issueDate  the date the book was issued
     * @param returnDate the date the book is being returned
     * @return           fine amount in INR (0.0 if not overdue)
     */
    public static double calculateFine(LocalDate issueDate, LocalDate returnDate) {
        return calculateFine(issueDate, returnDate,
                DEFAULT_GRACE_DAYS, DEFAULT_RATE_PER_DAY);
    }

    /**
     * Calculates fine with default grace period but custom rate.
     */
    public static double calculateFine(LocalDate issueDate, LocalDate returnDate,
                                       double ratePerDay) {
        return calculateFine(issueDate, returnDate, DEFAULT_GRACE_DAYS, ratePerDay);
    }

    /**
     * Returns the number of days the return is overdue (negative = returned early).
     *
     * @param issueDate  date of issue
     * @param returnDate date of return
     * @param graceDays  allowed free borrowing period
     * @return           days overdue (0 or negative = on time)
     */
    public static long getDaysOverdue(LocalDate issueDate, LocalDate returnDate,
                                      int graceDays) {
        if (issueDate == null || returnDate == null) return 0;
        LocalDate dueDate = issueDate.plusDays(graceDays);
        return ChronoUnit.DAYS.between(dueDate, returnDate);
    }

    /**
     * Returns true if a book is overdue (past grace period).
     *
     * @param issueDate  original issue date
     * @param checkDate  date to check against
     * @return           true if checkDate is past issueDate + grace days
     */
    public static boolean isOverdue(LocalDate issueDate, LocalDate checkDate) {
        if (issueDate == null || checkDate == null) return false;
        return checkDate.isAfter(issueDate.plusDays(DEFAULT_GRACE_DAYS));
    }

    /**
     * Formats a fine amount as an INR currency string.
     * Returns "—" for zero amounts.
     *
     * @param fine the calculated fine
     * @return     formatted string, e.g. "₹25.00" or "—"
     */
    public static String formatFine(double fine) {
        return fine > 0 ? String.format("₹%.2f", fine) : "—";
    }
}
