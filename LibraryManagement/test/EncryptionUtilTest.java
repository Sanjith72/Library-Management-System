package test;

import util.EncryptionUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for EncryptionUtil (AES-128/CBC).
 * Covers: round-trip, semantic security, null/empty handling, isEncrypted
 * heuristic.
 */
class EncryptionUtilTest {

    @Test
    @DisplayName("Encrypt-then-decrypt round-trip preserves plain text")
    void roundTrip() {
        String plain = "admin@library.com";
        String cipher = EncryptionUtil.encrypt(plain);
        assertEquals(plain, EncryptionUtil.decrypt(cipher));
    }

    @Test
    @DisplayName("CBC mode: encrypting the same text twice produces different cipher texts")
    void semanticSecurity() {
        String plain = "same@email.com";
        String c1 = EncryptionUtil.encrypt(plain);
        String c2 = EncryptionUtil.encrypt(plain);
        assertNotEquals(c1, c2, "CBC with random IV should produce different ciphers");
        assertEquals(EncryptionUtil.decrypt(c1), EncryptionUtil.decrypt(c2));
    }

    @Test
    @DisplayName("Null input returns null")
    void nullInput() {
        assertNull(EncryptionUtil.encrypt(null));
        assertNull(EncryptionUtil.decrypt(null));
    }

    @Test
    @DisplayName("Empty string returns empty string")
    void emptyInput() {
        assertEquals("", EncryptionUtil.encrypt(""));
        assertEquals("", EncryptionUtil.decrypt(""));
    }

    @Test
    @DisplayName("isEncrypted recognizes Base64-like strings")
    void isEncrypted_true() {
        String cipher = EncryptionUtil.encrypt("test@example.com");
        assertTrue(EncryptionUtil.isEncrypted(cipher));
    }

    @Test
    @DisplayName("isEncrypted rejects plain text")
    void isEncrypted_plain() {
        // Normal email won't look like properly padded Base64
        assertFalse(EncryptionUtil.isEncrypted("hello@world.com"));
    }

    @Test
    @DisplayName("Decrypting garbled text throws RuntimeException")
    void decryptGarbled_throws() {
        assertThrows(RuntimeException.class,
                () -> EncryptionUtil.decrypt("notarealciphertext=="));
    }
}
