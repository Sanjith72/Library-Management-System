import java.io.Serializable;

/**
 * Book — model class representing a library book.
 *
 * Purpose  : Core data entity of the system. Holds bibliographic information
 *            and real-time stock state (quantity vs. issued copies).
 *
 * Fields   :
 *   - id          : unique catalogue identifier (e.g. "B001")
 *   - title       : book title
 *   - author      : author's full name
 *   - genre       : subject/genre category (optional, added for real-world richness)
 *   - quantity    : copies currently available on the shelf
 *   - issuedCount : copies currently out with borrowers
 *
 * Role in System : Persisted via FileUtil, managed by LibraryManager,
 *                  displayed in all three main tabs of the UI.
 * Implements Serializable for file-based persistence.
 */
public class Book implements Serializable, Comparable<Book> {

    private static final long serialVersionUID = 2L;   // bumped for new genre field

    private String id;
    private String title;
    private String author;
    private String genre;       // NEW — optional genre/subject category
    private int quantity;
    private int issuedCount;

    /**
     * Primary constructor (backward-compatible: genre defaults to "General").
     */
    public Book(String id, String title, String author, int quantity) {
        this(id, title, author, "General", quantity);
    }

    /**
     * Full constructor with genre support.
     *
     * @param id       unique book identifier
     * @param title    book title
     * @param author   author name
     * @param genre    subject / genre category
     * @param quantity total copies on shelf
     */
    public Book(String id, String title, String author, String genre, int quantity) {
        this.id          = id.trim();
        this.title       = title.trim();
        this.author      = author.trim();
        this.genre       = (genre == null || genre.trim().isEmpty()) ? "General" : genre.trim();
        this.quantity    = quantity;
        this.issuedCount = 0;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getId()          { return id; }
    public String getTitle()       { return title; }
    public String getAuthor()      { return author; }
    public String getGenre()       { return genre; }
    public int    getQuantity()    { return quantity; }
    public int    getIssuedCount() { return issuedCount; }

    /** Derived status string shown in the Status column. */
    public String getStatus() {
        if (quantity == 0)  return "Out of Stock";
        if (quantity < 2)   return "Low Stock";
        return "Available";
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(String id)                 { this.id = id.trim(); }
    public void setTitle(String title)           { this.title = title.trim(); }
    public void setAuthor(String author)         { this.author = author.trim(); }
    public void setGenre(String genre)           { this.genre = genre == null ? "General" : genre.trim(); }
    public void setQuantity(int quantity)        { this.quantity = quantity; }
    public void setIssuedCount(int issuedCount)  { this.issuedCount = issuedCount; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    public boolean isAvailable()   { return quantity > 0; }
    public boolean isLowStock()    { return quantity > 0 && quantity < 2; }
    public boolean isOutOfStock()  { return quantity == 0; }

    /**
     * Natural ordering by title (case-insensitive), then by ID.
     * Enables Collections.sort(bookList) for consistent display.
     */
    @Override
    public int compareTo(Book other) {
        int c = this.title.compareToIgnoreCase(other.title);
        return c != 0 ? c : this.id.compareToIgnoreCase(other.id);
    }

    @Override
    public String toString() {
        return String.format("Book[id=%s, title=%s, author=%s, genre=%s, qty=%d, issued=%d]",
                id, title, author, genre, quantity, issuedCount);
    }
}
