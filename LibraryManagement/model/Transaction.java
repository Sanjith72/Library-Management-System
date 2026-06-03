package model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Transaction — records one issue or return event in the library.
 *
 * Purpose  : Provides a full audit trail of every book borrowing.
 *            Fine is auto-computed by FineCalculator when a book is returned.
 *
 * Fields   :
 *   - transactionId      : unique ID (e.g. "TXN-001")
 *   - bookId             : the Book's ID
 *   - bookTitle          : snapshot of title at issue time (denormalised)
 *   - borrowerUsername   : the User who borrowed the book
 *   - issueDate          : date the book was issued
 *   - expectedReturnDate : issueDate + grace period (default 7 days)
 *   - actualReturnDate   : date the book was actually returned (null if still out)
 *   - fine               : overdue fine in INR (₹0 if returned on time)
 *   - status             : ISSUED | RETURNED | OVERDUE
 *
 * Role in System : Created by LibraryService.issueBook(), updated by
 *                  LibraryService.returnBook(), stored by FileUtil.
 */
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Lifecycle state of a transaction. */
    public enum Status { ISSUED, RETURNED, OVERDUE }

    private String    transactionId;
    private String    bookId;
    private String    bookTitle;
    private String    borrowerUsername;
    private LocalDate issueDate;
    private LocalDate expectedReturnDate;
    private LocalDate actualReturnDate;   // null until book is returned
    private double    fine;               // INR, 0.0 if no overdue
    private Status    status;

    /**
     * Constructor used when issuing a book.
     * actualReturnDate is null and status is ISSUED.
     */
    public Transaction(String transactionId, String bookId, String bookTitle,
                       String borrowerUsername, LocalDate issueDate,
                       LocalDate expectedReturnDate) {
        this.transactionId      = transactionId;
        this.bookId             = bookId;
        this.bookTitle          = bookTitle;
        this.borrowerUsername   = borrowerUsername;
        this.issueDate          = issueDate;
        this.expectedReturnDate = expectedReturnDate;
        this.actualReturnDate   = null;
        this.fine               = 0.0;
        this.status             = Status.ISSUED;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String    getTransactionId()      { return transactionId; }
    public String    getBookId()             { return bookId; }
    public String    getBookTitle()          { return bookTitle; }
    public String    getBorrowerUsername()   { return borrowerUsername; }
    public LocalDate getIssueDate()          { return issueDate; }
    public LocalDate getExpectedReturnDate() { return expectedReturnDate; }
    public LocalDate getActualReturnDate()   { return actualReturnDate; }
    public double    getFine()               { return fine; }
    public Status    getStatus()             { return status; }

    /** Human-readable status string for table display. */
    public String getStatusDisplay() {
        switch (status) {
            case ISSUED:   return "Issued";
            case RETURNED: return "Returned";
            case OVERDUE:  return "Overdue";
            default:       return "Unknown";
        }
    }

    /** Returns fine as a formatted currency string, e.g. "₹25.00". */
    public String getFineDisplay() {
        return fine > 0 ? String.format("₹%.2f", fine) : "—";
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setActualReturnDate(LocalDate date) { this.actualReturnDate = date; }
    public void setFine(double fine)                { this.fine = fine; }
    public void setStatus(Status status)            { this.status = status; }

    @Override
    public String toString() {
        return String.format("Transaction[id=%s, book=%s, borrower=%s, status=%s, fine=₹%.2f]",
                transactionId, bookId, borrowerUsername, status, fine);
    }
}
