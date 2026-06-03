import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DashboardUtil — pure analytics on the book catalogue.
 *
 * All methods are stateless and receive the list they operate on.
 * Main and the Dashboard tab query these methods to populate counters
 * and the low-stock alert table.
 */
public class DashboardUtil {

    // ── Basic Counts ──────────────────────────────────────────────────────────

    /** Total number of distinct book titles in the catalogue. */
    public static int getTotalBooks(ArrayList<Book> books) {
        return books.size();
    }

    /** Number of titles that have at least one copy on the shelf. */
    public static int getAvailableCount(ArrayList<Book> books) {
        return (int) books.stream().filter(Book::isAvailable).count();
    }

    /** Sum of all currently-issued copies across every title. */
    public static int getTotalIssuedCopies(ArrayList<Book> books) {
        return books.stream().mapToInt(Book::getIssuedCount).sum();
    }

    /** Number of titles with quantity > 0 but < 2 (low stock warning). */
    public static int getLowStockCount(ArrayList<Book> books) {
        return (int) books.stream().filter(Book::isLowStock).count();
    }

    /** Number of titles with zero copies left on the shelf. */
    public static int getOutOfStockCount(ArrayList<Book> books) {
        return (int) books.stream().filter(Book::isOutOfStock).count();
    }

    // ── Derived Analytics ─────────────────────────────────────────────────────

    /**
     * Returns books whose shelf quantity is less than 2, sorted by
     * quantity ascending (most urgent first), then by title.
     */
    public static List<Book> getLowStockBooks(ArrayList<Book> books) {
        return books.stream()
                .filter(b -> b.getQuantity() < 2)
                .sorted(Comparator.comparingInt(Book::getQuantity)
                        .thenComparing(Book::getTitle))
                .collect(Collectors.toList());
    }

    /**
     * Returns a human-readable string for the most-issued book, e.g.
     * {@code "Clean Code  (7 copies out)"}.
     * Returns {@code "None"} if nothing has been issued yet.
     */
    public static String getMostIssuedTitle(ArrayList<Book> books) {
        return books.stream()
                .filter(b -> b.getIssuedCount() > 0)
                .max(Comparator.comparingInt(Book::getIssuedCount))
                .map(b -> b.getTitle() + "  (" + b.getIssuedCount() + " copies out)")
                .orElse("None");
    }

    /**
     * Returns the percentage of all copies that are currently issued.
     * Formula: {@code issuedCopies / totalCopies * 100}.
     * Returns 0.0 if the catalogue is empty.
     */
    public static double getStockUtilization(ArrayList<Book> books) {
        int total = books.stream()
                .mapToInt(b -> b.getQuantity() + b.getIssuedCount())
                .sum();
        int issued = getTotalIssuedCopies(books);
        return total == 0 ? 0.0 : (issued * 100.0 / total);
    }

    /**
     * Builds a one-line summary string suitable for a status bar, e.g.
     * {@code "74 books · 61 available · 13 issued · 3 low stock"}.
     */
    public static String buildSummary(ArrayList<Book> books) {
        return getTotalBooks(books)      + " books  ·  "
             + getAvailableCount(books)  + " available  ·  "
             + getTotalIssuedCopies(books) + " issued  ·  "
             + getLowStockCount(books)   + " low stock";
    }
}
