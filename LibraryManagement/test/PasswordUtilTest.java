package test;

import util.PasswordUtil;
import exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PasswordUtil.
 * Covers: salted hashing, verification, validation rules, strength ratings.
 */
class PasswordUtilTest {

    // ── Salted Hashing ──────────────────────────────────────────────────────

    @Test
    @DisplayName("Hash with salt is deterministic for same inputs")
    void hash_deterministic() {
        String salt = PasswordUtil.generateSalt();
        String h1   = PasswordUtil.hash("Admin@123", salt);
        String h2   = PasswordUtil.hash("Admin@123", salt);
        assertEquals(h1, h2);
    }

    @Test
    @DisplayName("Different salts produce different hashes")
    void differentSalts_differentHashes() {
        String s1 = PasswordUtil.generateSalt();
        String s2 = PasswordUtil.generateSalt();
        assertNotEquals(PasswordUtil.hash("Admin@123", s1),
                        PasswordUtil.hash("Admin@123", s2));
    }

    @Test
    @DisplayName("Hash is 64-character hex string (SHA-256)")
    void hash_length64() {
        String salt = PasswordUtil.generateSalt();
        assertEquals(64, PasswordUtil.hash("Test@123", salt).length());
    }

    // ── Verification ────────────────────────────────────────────────────────

    @Test
    @DisplayName("Verify correct password with salt returns true")
    void verify_correct() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash("Secure@99", salt);
        assertTrue(PasswordUtil.verify("Secure@99", hash, salt));
    }

    @Test
    @DisplayName("Verify wrong password with salt returns false")
    void verify_wrong() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash("Secure@99", salt);
        assertFalse(PasswordUtil.verify("WrongPwd!", hash, salt));
    }

    @Test
    @DisplayName("Verify null password returns false")
    void verify_null() {
        assertFalse(PasswordUtil.verify(null, "somehash", "somesalt"));
    }

    @Test
    @DisplayName("Backward compat: verify without salt")
    void verify_noSalt() {
        String hash = PasswordUtil.hash("Admin@123");
        assertTrue(PasswordUtil.verify("Admin@123", hash));
    }

    // ── Validation ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Valid password passes all rules")
    void validate_strong() {
        assertDoesNotThrow(() -> PasswordUtil.validate("Admin@123"));
    }

    @Test
    @DisplayName("Short password throws exception")
    void validate_tooShort() {
        assertThrows(InvalidInputException.class,
                () -> PasswordUtil.validate("Ab1!"));
    }

    @Test
    @DisplayName("No uppercase throws exception")
    void validate_noUpper() {
        assertThrows(InvalidInputException.class,
                () -> PasswordUtil.validate("admin@123"));
    }

    @Test
    @DisplayName("No digit throws exception")
    void validate_noDigit() {
        assertThrows(InvalidInputException.class,
                () -> PasswordUtil.validate("Admin@abc"));
    }

    @Test
    @DisplayName("No special char throws exception")
    void validate_noSpecial() {
        assertThrows(InvalidInputException.class,
                () -> PasswordUtil.validate("Admin1234"));
    }

    // ── Strength ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Empty password returns —")
    void strength_empty() {
        assertEquals("—", PasswordUtil.getStrength(""));
    }

    @Test
    @DisplayName("Short password is Weak")
    void strength_weak() {
        assertEquals("Weak", PasswordUtil.getStrength("abc"));
    }

    @Test
    @DisplayName("Long complex password is Very Strong")
    void strength_veryStrong() {
        assertEquals("Very Strong", PasswordUtil.getStrength("Admin@123456!"));
    }

    // ── Salt Generation ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Generated salt is not null and not empty")
    void salt_notEmpty() {
        String salt = PasswordUtil.generateSalt();
        assertNotNull(salt);
        assertFalse(salt.isEmpty());
    }

    @Test
    @DisplayName("Two generated salts are different")
    void salt_unique() {
        assertNotEquals(PasswordUtil.generateSalt(), PasswordUtil.generateSalt());
    }
}
