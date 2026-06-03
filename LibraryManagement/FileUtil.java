import java.io.*;
import java.util.ArrayList;

/**
 * Utility class for persisting the book catalogue to disk.
 * Uses Java Object Serialization (books.dat) — no external libraries needed.
 */
public class FileUtil {

    private static final String FILE_PATH = "books.dat";

    /** Serializes the entire book list to books.dat. */
    public static void saveBooks(ArrayList<Book> books) {
        try (ObjectOutputStream oos =
                new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(FILE_PATH)))) {
            oos.writeObject(books);
        } catch (IOException e) {
            System.err.println("[FileUtil] Error saving books: " + e.getMessage());
        }
    }

    /**
     * Deserializes the book list from books.dat.
     * Returns an empty list if the file does not exist or is corrupted.
     */
    @SuppressWarnings("unchecked")
    public static ArrayList<Book> loadBooks() {
        File file = new File(FILE_PATH);
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois =
                new ObjectInputStream(new BufferedInputStream(new FileInputStream(FILE_PATH)))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                return (ArrayList<Book>) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[FileUtil] Could not load books.dat — starting fresh. (" + e.getMessage() + ")");
        }
        return new ArrayList<>();
    }
}
