package exceptions;

/**
 * BookNotAvailableException — thrown when a book cannot be issued.
 *
 * Purpose  : Differentiates "book out of stock" from other library errors,
 *            enabling precise error recovery and UI messaging.
 * Methods  : Inherits all Exception methods; additionally exposes the
 *            book ID that triggered the exception via getBookId().
 * Role     : Thrown by LibraryService.issueBook() when the requested
 *            book's quantity is zero (out of stock).
 */
public class BookNotAvailableException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String bookId;

    /**
     * @param bookId  the Book.id that was unavailable
     * @param message human-readable description of the problem
     */
    public BookNotAvailableException(String bookId, String message) {
        super(message);
        this.bookId = bookId;
    }

    /** Returns the ID of the unavailable book. */
    public String getBookId() {
        return bookId;
    }
}
