import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Core business-logic layer for the Library Management System.
 * All mutating operations persist to disk immediately via FileUtil.
 */
public class LibraryManager {

    private ArrayList<Book> books;

    public LibraryManager() {
        books = FileUtil.loadBooks();
    }

    // ── CRUD Operations ──────────────────────────────────────────────────────

    /**
     * Adds a new book to the catalogue.
     * @throws Exception if a book with the same ID already exists.
     */
    public void addBook(Book book) throws Exception {
        if (book.getId().isEmpty())     throw new Exception("Book ID cannot be empty.");
        if (book.getTitle().isEmpty())  throw new Exception("Title cannot be empty.");
        if (book.getAuthor().isEmpty()) throw new Exception("Author cannot be empty.");
        if (book.getQuantity() < 0)     throw new Exception("Quantity cannot be negative.");

        if (findById(book.getId()) != null) {
            throw new Exception("A book with ID \"" + book.getId() + "\" already exists.\nUse Update to modify it.");
        }
        books.add(book);
        FileUtil.saveBooks(books);
    }

    /**
     * Updates an existing book's title, author, and quantity.
     * Preserves the current issuedCount.
     * @throws Exception if the book is not found.
     */
    public void updateBook(Book updated) throws Exception {
        if (updated.getTitle().isEmpty())  throw new Exception("Title cannot be empty.");
        if (updated.getAuthor().isEmpty()) throw new Exception("Author cannot be empty.");
        if (updated.getQuantity() < 0)     throw new Exception("Quantity cannot be negative.");

        Book existing = findById(updated.getId());
        if (existing == null) {
            throw new Exception("Book with ID \"" + updated.getId() + "\" not found.");
        }
        // Validate: total quantity must not fall below currently issued copies
        if (updated.getQuantity() < existing.getIssuedCount()) {
            throw new Exception("New quantity (" + updated.getQuantity()
                + ") is less than currently issued copies (" + existing.getIssuedCount() + ").");
        }
        existing.setTitle(updated.getTitle());
        existing.setAuthor(updated.getAuthor());
        existing.setGenre(updated.getGenre());       // ← genre update fix
        existing.setQuantity(updated.getQuantity());
        FileUtil.saveBooks(books);
    }

    /**
     * Removes a book from the catalogue.
     * @throws Exception if the book is not found.
     */
    public void deleteBook(String id) throws Exception {
        Book book = findById(id);
        if (book == null) {
            throw new Exception("Book with ID \"" + id + "\" not found.");
        }
        books.remove(book);
        FileUtil.saveBooks(books);
    }

    // ── Issue / Return ───────────────────────────────────────────────────────

    /**
     * Issues one copy of a book (decreases quantity by 1).
     * @throws Exception if not found or out of stock.
     */
    public void issueBook(String id) throws Exception {
        Book book = findById(id);
        if (book == null) {
            throw new Exception("Book with ID \"" + id + "\" not found.");
        }
        if (book.getQuantity() <= 0) {
            throw new Exception("\"" + book.getTitle() + "\" is currently out of stock.");
        }
        book.setQuantity(book.getQuantity() - 1);
        book.setIssuedCount(book.getIssuedCount() + 1);
        FileUtil.saveBooks(books);
    }

    /**
     * Returns one copy of a book (increases quantity by 1).
     * @throws Exception if not found or no copies are currently issued.
     */
    public void returnBook(String id) throws Exception {
        Book book = findById(id);
        if (book == null) {
            throw new Exception("Book with ID \"" + id + "\" not found.");
        }
        if (book.getIssuedCount() <= 0) {
            throw new Exception("No copies of \"" + book.getTitle() + "\" are currently issued.");
        }
        book.setQuantity(book.getQuantity() + 1);
        book.setIssuedCount(book.getIssuedCount() - 1);
        FileUtil.saveBooks(books);
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    /** Full-text search across ID, title, author, and genre (case-insensitive). */
    public List<Book> searchBooks(String query) {
        String q = query.toLowerCase().trim();
        if (q.isEmpty()) return new ArrayList<>(books);
        return books.stream()
                .filter(b -> b.getId().toLowerCase().contains(q)
                          || b.getTitle().toLowerCase().contains(q)
                          || b.getAuthor().toLowerCase().contains(q)
                          || b.getGenre().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public ArrayList<Book> getAllBooks()       { return books; }

    public List<Book> getAvailableBooks() {
        return books.stream().filter(Book::isAvailable).collect(Collectors.toList());
    }

    public List<Book> getIssuedBooks() {
        return books.stream().filter(b -> b.getIssuedCount() > 0).collect(Collectors.toList());
    }

    // ── Dashboard Aggregates ──────────────────────────────────────────────────

    public int getTotalBooks()         { return books.size(); }
    public int getAvailableCount()     { return (int) books.stream().filter(Book::isAvailable).count(); }
    public int getTotalIssuedCopies()  { return books.stream().mapToInt(Book::getIssuedCount).sum(); }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private Book findById(String id) {
        return books.stream()
                .filter(b -> b.getId().equalsIgnoreCase(id.trim()))
                .findFirst()
                .orElse(null);
    }
}
