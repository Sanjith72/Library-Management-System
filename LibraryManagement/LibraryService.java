import exceptions.BookNotAvailableException;
import model.Transaction;
import model.Transaction.Status;
import repository.TransactionRepository;
import util.FineCalculator;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * LibraryService — enhanced business logic layer for book operations.
 *
 * Purpose : Wraps LibraryManager to add Transaction recording, fine
 * calculation, overdue detection, borrowing limits, and CSV export.
 *
 * Features :
 * - issueBook() with borrowing limit enforcement (max 3 per user)
 * - returnBook() with automatic fine calculation
 * - refreshOverdueStatus() for startup scan
 * - exportTransactionsCsv() for report generation
 */
public class LibraryService {

    public static final int MAX_BOOKS_PER_USER = 3;

    private final LibraryManager libraryManager;
    private final TransactionRepository txnRepo;

    public LibraryService() {
        this.libraryManager = new LibraryManager();
        this.txnRepo = new TransactionRepository();
    }

    // ── Issue a Book ─────────────────────────────────────────────────────────

    /**
     * Issues one copy of a book (with borrowing limit enforcement).
     * Each user may hold at most MAX_BOOKS_PER_USER books simultaneously.
     */
    public Transaction issueBook(String bookId, String borrowerUsername)
            throws BookNotAvailableException, Exception {

        // Borrowing limit check
        long activeCount = txnRepo.getAll().stream()
                .filter(t -> t.getBorrowerUsername().equalsIgnoreCase(borrowerUsername)
                        && (t.getStatus() == Status.ISSUED || t.getStatus() == Status.OVERDUE))
                .count();
        if (activeCount >= MAX_BOOKS_PER_USER) {
            throw new Exception("Borrowing limit reached! \"" + borrowerUsername
                    + "\" already has " + activeCount + " book(s) issued (max "
                    + MAX_BOOKS_PER_USER + ").");
        }

        Book book = libraryManager.getAllBooks().stream()
                .filter(b -> b.getId().equalsIgnoreCase(bookId.trim()))
                .findFirst()
                .orElseThrow(() -> new Exception(
                        "Book with ID \"" + bookId + "\" not found."));

        if (!book.isAvailable()) {
            throw new BookNotAvailableException(bookId,
                    "\"" + book.getTitle() + "\" is currently out of stock.");
        }

        libraryManager.issueBook(bookId);

        LocalDate today = LocalDate.now();
        LocalDate dueDate = today.plusDays(FineCalculator.DEFAULT_GRACE_DAYS);
        String txnId = txnRepo.nextTransactionId();

        Transaction txn = new Transaction(txnId, book.getId(), book.getTitle(),
                borrowerUsername, today, dueDate);
        txnRepo.add(txn);
        return txn;
    }

    // ── Return a Book ─────────────────────────────────────────────────────────

    public Transaction returnBook(String bookId, String borrowerUsername)
            throws Exception {

        Transaction txn = txnRepo.findOpenByBookAndBorrower(bookId, borrowerUsername);
        libraryManager.returnBook(bookId);

        if (txn == null)
            return null;

        LocalDate today = LocalDate.now();
        double fine = FineCalculator.calculateFine(txn.getIssueDate(), today);

        txn.setActualReturnDate(today);
        txn.setFine(fine);
        txn.setStatus(Status.RETURNED);
        txnRepo.update(txn);
        return txn;
    }

    // ── Transaction Queries ───────────────────────────────────────────────────

    public List<Transaction> getAllTransactions() {
        List<Transaction> all = txnRepo.getAll();
        all.sort((a, b) -> {
            if (a.getIssueDate() == null || b.getIssueDate() == null)
                return 0;
            return b.getIssueDate().compareTo(a.getIssueDate());
        });
        return all;
    }

    public List<Transaction> getIssuedTransactions() {
        return txnRepo.getAll().stream()
                .filter(t -> t.getStatus() == Status.ISSUED)
                .collect(Collectors.toList());
    }

    public List<Transaction> getOverdueTransactions() {
        return txnRepo.getAll().stream()
                .filter(t -> t.getStatus() == Status.OVERDUE)
                .collect(Collectors.toList());
    }

    public List<Transaction> getUserHistory(String username) {
        return txnRepo.findByBorrower(username);
    }

    /**
     * Returns the count of currently active (ISSUED + OVERDUE) books for a user.
     */
    public long getActiveIssueCount(String username) {
        return txnRepo.getAll().stream()
                .filter(t -> t.getBorrowerUsername().equalsIgnoreCase(username)
                        && (t.getStatus() == Status.ISSUED || t.getStatus() == Status.OVERDUE))
                .count();
    }

    /**
     * Scans ISSUED transactions and marks any past-due as OVERDUE.
     */
    public void refreshOverdueStatus() {
        LocalDate today = LocalDate.now();
        txnRepo.getAll().stream()
                .filter(t -> t.getStatus() == Status.ISSUED
                        && t.getExpectedReturnDate() != null
                        && today.isAfter(t.getExpectedReturnDate()))
                .forEach(t -> {
                    t.setStatus(Status.OVERDUE);
                    txnRepo.update(t);
                });
    }

    // ── CSV Export ─────────────────────────────────────────────────────────────

    /**
     * Exports all transactions to a CSV file.
     * 
     * @param filePath path to save the CSV
     * @throws IOException if file writing fails
     */
    public void exportTransactionsCsv(String filePath) throws IOException {
        List<Transaction> all = getAllTransactions();
        try (FileWriter fw = new FileWriter(filePath)) {
            fw.write("Transaction ID,Book ID,Book Title,Borrower,Issue Date,"
                    + "Due Date,Return Date,Fine,Status\n");
            for (Transaction t : all) {
                fw.write(String.format("%s,%s,\"%s\",%s,%s,%s,%s,%s,%s\n",
                        t.getTransactionId(),
                        t.getBookId(),
                        t.getBookTitle().replace("\"", "\"\""),
                        t.getBorrowerUsername(),
                        t.getIssueDate() != null ? t.getIssueDate() : "",
                        t.getExpectedReturnDate() != null ? t.getExpectedReturnDate() : "",
                        t.getActualReturnDate() != null ? t.getActualReturnDate() : "",
                        t.getFineDisplay(),
                        t.getStatusDisplay()));
            }
        }
    }

    public LibraryManager getLibraryManager() {
        return libraryManager;
    }
}
