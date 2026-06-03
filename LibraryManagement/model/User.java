package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * User — represents a system user (Librarian or Member).
 *
 * Purpose  : Stores authentication credentials and profile info.
 *            Passwords are NEVER stored in plain text — only the SHA-256
 *            hash (with per-user salt) is persisted. The email is stored
 *            AES-CBC encrypted on disk.
 *
 * Fields   :
 *   - username       : unique login identifier
 *   - passwordHash   : SHA-256(salt + password) hash
 *   - salt           : per-user random 16-byte salt (Base64-encoded)
 *   - encryptedEmail : AES-CBC encrypted email address
 *   - role           : LIBRARIAN (full access) or MEMBER (limited access)
 *   - loginAttempts  : failed login counter (for lockout)
 *   - locked         : whether account is locked after too many failures
 *   - createdAt      : registration timestamp
 *
 * Role in System : Created by UserService.register(), authenticated by
 *                  UserService.login(), stored by UserRepository.
 */
public class User implements Serializable {

    private static final long serialVersionUID = 2L;  // bumped for salt + lockout fields

    /** Defines the two roles in the library system. */
    public enum Role { LIBRARIAN, MEMBER }

    private String        username;
    private String        passwordHash;   // SHA-256(salt + password)
    private String        salt;           // per-user random salt (Base64)
    private String        encryptedEmail; // AES-CBC encrypted email
    private Role          role;
    private int           loginAttempts;  // failed login counter
    private boolean       locked;         // locked after 5 failures
    private LocalDateTime createdAt;

    /**
     * Full constructor (with salt) used by UserService for new registrations.
     */
    public User(String username, String passwordHash, String salt,
                String encryptedEmail, Role role) {
        this.username       = username.trim().toLowerCase();
        this.passwordHash   = passwordHash;
        this.salt           = salt;
        this.encryptedEmail = encryptedEmail;
        this.role           = role;
        this.loginAttempts  = 0;
        this.locked         = false;
        this.createdAt      = LocalDateTime.now();
    }

    /**
     * Backward-compatible constructor (no salt). Used for legacy seed accounts.
     */
    public User(String username, String passwordHash,
                String encryptedEmail, Role role) {
        this(username, passwordHash, null, encryptedEmail, role);
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String        getUsername()       { return username; }
    public String        getPasswordHash()   { return passwordHash; }
    public String        getSalt()           { return salt; }
    public String        getEncryptedEmail() { return encryptedEmail; }
    public Role          getRole()           { return role; }
    public int           getLoginAttempts()  { return loginAttempts; }
    public boolean       isLocked()          { return locked; }
    public LocalDateTime getCreatedAt()      { return createdAt; }

    /** Returns role as a human-readable string (e.g. "Librarian"). */
    public String getRoleDisplay() {
        return role == Role.LIBRARIAN ? "Librarian" : "Member";
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setPasswordHash(String passwordHash)   { this.passwordHash = passwordHash; }
    public void setSalt(String salt)                   { this.salt = salt; }
    public void setEncryptedEmail(String email)        { this.encryptedEmail = email; }
    public void setRole(Role role)                     { this.role = role; }
    public void setLoginAttempts(int attempts)         { this.loginAttempts = attempts; }
    public void setLocked(boolean locked)              { this.locked = locked; }

    // ── Login Attempt Helpers ────────────────────────────────────────────────

    /** Increments failed login counter. Locks account after 5 failures. */
    public void recordFailedLogin() {
        this.loginAttempts++;
        if (this.loginAttempts >= 5) {
            this.locked = true;
        }
    }

    /** Resets counter and unlocks account on successful login. */
    public void resetLoginAttempts() {
        this.loginAttempts = 0;
        this.locked = false;
    }

    @Override
    public String toString() {
        return String.format("User[username=%s, role=%s, locked=%s, createdAt=%s]",
                username, role, locked, createdAt);
    }
}
