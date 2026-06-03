package service;

import exceptions.InvalidInputException;
import exceptions.InvalidLoginException;
import model.User;
import repository.UserRepository;
import util.EncryptionUtil;
import util.PasswordUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * UserService — business logic for user management and authentication.
 *
 * Features:
 *   - register() with salted SHA-256 hashing + AES-CBC email encryption
 *   - login() with salt-aware hash verification + account lockout (5 failures)
 *   - changePassword() for the logged-in user
 *   - deleteUser() for admin user management
 *   - getDecryptedEmail() for display in the Auth tab
 *   - getActiveIssueCount() for borrowing limit enforcement
 */
public class UserService {

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int MAX_BORROW_LIMIT   = 3;

    private final UserRepository userRepo;

    public UserService() {
        this.userRepo = new UserRepository();
    }

    // ── Registration ─────────────────────────────────────────────────────────

    /**
     * Registers a new user with per-user salt and AES-CBC encrypted email.
     */
    public void register(String username, String email, String password,
                         String confirmPassword, User.Role role)
            throws InvalidInputException {

        if (username == null || username.trim().isEmpty())
            throw new InvalidInputException("Username cannot be empty.");
        if (username.trim().length() < 3)
            throw new InvalidInputException("Username must be at least 3 characters.");
        if (userRepo.existsByUsername(username.trim()))
            throw new InvalidInputException("Username \"" + username.trim() + "\" is already taken.");
        if (email == null || email.trim().isEmpty())
            throw new InvalidInputException("Email cannot be empty.");
        if (!email.contains("@") || !email.contains("."))
            throw new InvalidInputException("Please enter a valid email address.");

        PasswordUtil.validate(password);

        if (!password.equals(confirmPassword))
            throw new InvalidInputException("Passwords do not match.");

        // Generate per-user salt, hash password with salt, encrypt email
        String salt           = PasswordUtil.generateSalt();
        String hash           = PasswordUtil.hash(password, salt);
        String encryptedEmail = EncryptionUtil.encrypt(email.trim());

        User user = new User(username.trim(), hash, salt, encryptedEmail, role);
        userRepo.add(user);
    }

    // ── Authentication ────────────────────────────────────────────────────────

    /**
     * Authenticates a user with login attempt limiting.
     * Locks account after 5 consecutive failed attempts.
     */
    public User login(String username, String password) throws InvalidLoginException {
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            throw new InvalidLoginException("Username and password are required.");
        }

        User user = userRepo.findByUsername(username.trim())
                .orElseThrow(() -> new InvalidLoginException(
                        "No account found for username \"" + username.trim() + "\"."));

        // Check lockout
        if (user.isLocked()) {
            throw new InvalidLoginException(
                    "Account is locked after " + MAX_LOGIN_ATTEMPTS
                  + " failed attempts. Contact an administrator.");
        }

        // Verify password (salt-aware)
        if (!PasswordUtil.verify(password, user.getPasswordHash(), user.getSalt())) {
            user.recordFailedLogin();
            userRepo.update(user);
            int remaining = MAX_LOGIN_ATTEMPTS - user.getLoginAttempts();
            String msg = "Incorrect password.";
            if (remaining > 0) msg += " " + remaining + " attempt(s) remaining.";
            else                msg += " Account is now locked.";
            throw new InvalidLoginException(msg);
        }

        // Successful login — reset counter
        user.resetLoginAttempts();
        userRepo.update(user);
        return user;
    }

    // ── Password Change ──────────────────────────────────────────────────────

    /**
     * Changes a user's password. Validates old password, enforces strength on new one.
     */
    public void changePassword(String username, String oldPassword,
                                String newPassword, String confirmNew)
            throws InvalidInputException {

        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new InvalidInputException("User not found."));

        if (!PasswordUtil.verify(oldPassword, user.getPasswordHash(), user.getSalt())) {
            throw new InvalidInputException("Current password is incorrect.");
        }

        PasswordUtil.validate(newPassword);

        if (!newPassword.equals(confirmNew)) {
            throw new InvalidInputException("New passwords do not match.");
        }

        String newSalt = PasswordUtil.generateSalt();
        String newHash = PasswordUtil.hash(newPassword, newSalt);
        user.setPasswordHash(newHash);
        user.setSalt(newSalt);
        userRepo.update(user);
    }

    // ── User Delete ──────────────────────────────────────────────────────────

    /**
     * Deletes a user by username. Cannot delete oneself.
     */
    public boolean deleteUser(String usernameToDelete, String currentUsername)
            throws InvalidInputException {
        if (usernameToDelete.equalsIgnoreCase(currentUsername)) {
            throw new InvalidInputException("You cannot delete your own account.");
        }
        return userRepo.deleteByUsername(usernameToDelete);
    }

    /**
     * Unlocks a locked user account (admin action).
     */
    public void unlockUser(String username) throws InvalidInputException {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new InvalidInputException("User not found."));
        user.resetLoginAttempts();
        userRepo.update(user);
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public List<User> getAllUsers() {
        return new ArrayList<>(userRepo.getAll());
    }

    public String getDecryptedEmail(User user) {
        try {
            return EncryptionUtil.decrypt(user.getEncryptedEmail());
        } catch (Exception e) {
            return "(error decrypting email)";
        }
    }

    /** Returns borrowing limit constant. */
    public int getBorrowLimit() { return MAX_BORROW_LIMIT; }
}
