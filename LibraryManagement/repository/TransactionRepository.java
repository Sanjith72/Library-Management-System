package repository;

import model.Transaction;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * TransactionRepository — persistence layer for Transaction objects.
 *
 * Purpose  : Manages the in-memory list of transactions and synchronises
 *            them with transactions.dat on disk.
 *
 * Methods  :
 *   - add(Transaction)                        → saves a new transaction
 *   - findById(String)                        → Transaction or null
 *   - findByBookId(String)                    → List of transactions for a book
 *   - findByBorrower(String)                  → transaction history for a user
 *   - findOpenByBookAndBorrower(bookId, user) → the active ISSUED transaction
 *   - getAll()                                → all transactions
 *   - save()                                  → flush to disk
 *
 * Role in System : Called exclusively by LibraryService; never by the UI directly.
 */
public class TransactionRepository {

    private static final String FILE_PATH = "transactions.dat";

    private ArrayList<Transaction> transactions;
    private int nextId;

    /** Constructs the repository and loads persisted transactions. */
    public TransactionRepository() {
        this.transactions = load();
        // Fix: compute max ID from existing data, not list size
        this.nextId = computeNextId();
    }

    /**
     * Scans all existing transactions to find the highest numeric ID suffix
     * and returns maxId + 1. Prevents ID collisions after deletions.
     */
    private int computeNextId() {
        int maxId = 0;
        for (Transaction t : transactions) {
            String tid = t.getTransactionId();
            if (tid != null && tid.startsWith("TXN-")) {
                try {
                    int num = Integer.parseInt(tid.substring(4));
                    if (num > maxId) maxId = num;
                } catch (NumberFormatException ignored) { }
            }
        }
        return maxId + 1;
    }

    // ── ID Generation ────────────────────────────────────────────────────────

    /** Returns the next unique transaction ID, e.g. "TXN-007". */
    public synchronized String nextTransactionId() {
        return String.format("TXN-%03d", nextId++);
    }

    // ── CRUD Operations ──────────────────────────────────────────────────────

    /**
     * Adds a transaction and persists immediately.
     * @param txn the fully constructed Transaction object
     */
    public void add(Transaction txn) {
        transactions.add(txn);
        save();
    }

    /**
     * Updates (replaces) an existing transaction in the list and persists.
     * Used by LibraryService when marking a transaction RETURNED.
     * The transaction is matched by transactionId.
     *
     * @param updated the updated Transaction object
     */
    public void update(Transaction updated) {
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getTransactionId()
                    .equals(updated.getTransactionId())) {
                transactions.set(i, updated);
                break;
            }
        }
        save();
    }

    /** @return the Transaction with the given ID, or null if not found. */
    public Transaction findById(String id) {
        return transactions.stream()
                .filter(t -> t.getTransactionId().equals(id))
                .findFirst().orElse(null);
    }

    /** @return all transactions where bookId matches. */
    public List<Transaction> findByBookId(String bookId) {
        return transactions.stream()
                .filter(t -> t.getBookId().equalsIgnoreCase(bookId))
                .collect(Collectors.toList());
    }

    /** @return all transactions for a given borrower (case-insensitive username). */
    public List<Transaction> findByBorrower(String username) {
        return transactions.stream()
                .filter(t -> t.getBorrowerUsername().equalsIgnoreCase(username))
                .collect(Collectors.toList());
    }

    /**
     * Finds the open (ISSUED) transaction for a specific book + borrower pair.
     * Used when processing a return to locate the right transaction to close.
     *
     * @param bookId   the book being returned
     * @param username the borrower returning the book
     * @return the open Transaction, or null if not found
     */
    public Transaction findOpenByBookAndBorrower(String bookId, String username) {
        return transactions.stream()
                .filter(t -> t.getBookId().equalsIgnoreCase(bookId)
                          && t.getBorrowerUsername().equalsIgnoreCase(username)
                          && t.getStatus() == Transaction.Status.ISSUED)
                .findFirst().orElse(null);
    }

    /** @return all transactions (defensive copy). */
    public ArrayList<Transaction> getAll() {
        return new ArrayList<>(transactions);
    }

    // ── Persistence ──────────────────────────────────────────────────────────

    /** Serialises the transaction list to transactions.dat. */
    public void save() {
        try (ObjectOutputStream oos =
                new ObjectOutputStream(new BufferedOutputStream(
                        new FileOutputStream(FILE_PATH)))) {
            oos.writeObject(transactions);
        } catch (IOException e) {
            System.err.println("[TransactionRepo] Error saving transactions: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private ArrayList<Transaction> load() {
        File file = new File(FILE_PATH);
        if (!file.exists() || file.length() == 0) return new ArrayList<>();
        try (ObjectInputStream ois =
                new ObjectInputStream(new BufferedInputStream(
                        new FileInputStream(FILE_PATH)))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                return (ArrayList<Transaction>) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[TransactionRepo] Could not load transactions.dat — "
                    + "starting fresh. (" + e.getMessage() + ")");
        }
        return new ArrayList<>();
    }
}
