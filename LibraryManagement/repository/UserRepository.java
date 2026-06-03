package repository;

import model.User;
import util.EncryptionUtil;
import util.PasswordUtil;

import java.io.*;
import java.util.ArrayList;
import java.util.Optional;

/**
 * UserRepository — persistence layer for User objects.
 *
 * Provides CRUD + delete operations used by UserService.
 * Automatically seeds a default admin account on first run.
 */
public class UserRepository {

    private static final String FILE_PATH = "users.dat";

    private ArrayList<User> users;

    public UserRepository() {
        this.users = load();
        if (users.isEmpty()) {
            seedDefaultAdmin();
        }
    }

    // ── CRUD Operations ──────────────────────────────────────────────────────

    public void add(User user) {
        users.add(user);
        save();
    }

    public Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return users.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst();
    }

    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }

    /**
     * Removes a user by username.
     * @return true if the user was found and removed
     */
    public boolean deleteByUsername(String username) {
        Optional<User> found = findByUsername(username);
        if (found.isPresent()) {
            users.remove(found.get());
            save();
            return true;
        }
        return false;
    }

    /** Updates the stored reference for a user (matched by username) and persists. */
    public void update(User updated) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUsername().equalsIgnoreCase(updated.getUsername())) {
                users.set(i, updated);
                break;
            }
        }
        save();
    }

    public ArrayList<User> getAll() {
        return new ArrayList<>(users);
    }

    // ── Persistence ──────────────────────────────────────────────────────────

    public void save() {
        try (ObjectOutputStream oos =
                new ObjectOutputStream(new BufferedOutputStream(
                        new FileOutputStream(FILE_PATH)))) {
            oos.writeObject(users);
        } catch (IOException e) {
            System.err.println("[UserRepository] Error saving users: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private ArrayList<User> load() {
        File file = new File(FILE_PATH);
        if (!file.exists() || file.length() == 0) return new ArrayList<>();
        try (ObjectInputStream ois =
                new ObjectInputStream(new BufferedInputStream(
                        new FileInputStream(FILE_PATH)))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                return (ArrayList<User>) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[UserRepository] Could not load users.dat — starting fresh. ("
                    + e.getMessage() + ")");
        }
        return new ArrayList<>();
    }

    // ── Seeding ──────────────────────────────────────────────────────────────

    /**
     * Creates a default LIBRARIAN account with salted password hash.
     * Credentials: admin / Admin@123
     */
    private void seedDefaultAdmin() {
        String salt           = PasswordUtil.generateSalt();
        String hash           = PasswordUtil.hash("Admin@123", salt);
        String encryptedEmail = EncryptionUtil.encrypt("admin@library.com");
        User admin = new User("admin", hash, salt, encryptedEmail, User.Role.LIBRARIAN);
        users.add(admin);
        save();
        System.out.println("[UserRepository] Default admin created: admin / Admin@123");
    }
}
