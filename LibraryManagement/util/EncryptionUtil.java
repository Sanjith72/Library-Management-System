package util;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * EncryptionUtil — AES-128/CBC symmetric encryption utility.
 *
 * Purpose  : Protects sensitive user data (e.g. email addresses) stored
 *            on disk. Uses AES in CBC mode with a random IV for each
 *            encryption call, providing semantic security (identical
 *            plain texts produce different cipher texts).
 *
 * Methods  :
 *   - encrypt(String plainText)  → Base64(IV + cipherText)
 *   - decrypt(String cipherText) → original plain text
 *   - getKey()                   → reads key from env var or uses default
 *
 * Security Notes (academic level):
 *   • CBC mode prevents ECB pattern-leaking vulnerability.
 *   • Random 16-byte IV is prepended to the cipher text before Base64 encoding.
 *   • Key is read from the LMS_AES_KEY environment variable when available;
 *     falls back to a hardcoded default for development convenience.
 *
 * Role in System : Called by UserService when saving (encrypt) and
 *                  displaying (decrypt) user email addresses.
 */
public class EncryptionUtil {

    private static final String ALGORITHM  = "AES";
    private static final String TRANSFORM  = "AES/CBC/PKCS5Padding";
    private static final int    IV_LENGTH  = 16; // bytes (128 bits)

    /** Default key (16 bytes). Overridden by LMS_AES_KEY env var if set. */
    private static final String DEFAULT_KEY = "LMS@SecureKey#16";

    private EncryptionUtil() { /* utility class */ }

    // ── Key Management ────────────────────────────────────────────────────────

    /**
     * Returns the AES secret key.
     * Reads from the environment variable LMS_AES_KEY first;
     * falls back to the hardcoded default.
     *
     * @return 16-byte key spec for AES-128
     */
    private static SecretKeySpec getKey() {
        String envKey = System.getenv("LMS_AES_KEY");
        byte[] keyBytes;
        if (envKey != null && envKey.length() >= 16) {
            keyBytes = envKey.substring(0, 16).getBytes();
        } else {
            keyBytes = DEFAULT_KEY.getBytes();
        }
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    // ── Encryption ────────────────────────────────────────────────────────────

    /**
     * Encrypts a plain-text string using AES-128/CBC with a random IV.
     * The output format is: Base64( IV[16 bytes] + cipherText[N bytes] ).
     *
     * @param plainText the text to encrypt (must not be null)
     * @return Base64-encoded string containing IV + cipher text
     * @throws RuntimeException if encryption fails
     */
    public static String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) return plainText;
        try {
            // Generate a cryptographically random IV for each call
            byte[] iv = new byte[IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORM);
            cipher.init(Cipher.ENCRYPT_MODE, getKey(), ivSpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes("UTF-8"));

            // Prepend IV to cipher text before Base64-encoding
            byte[] combined = new byte[IV_LENGTH + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, IV_LENGTH);
            System.arraycopy(encrypted, 0, combined, IV_LENGTH, encrypted.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed: " + e.getMessage(), e);
        }
    }

    // ── Decryption ────────────────────────────────────────────────────────────

    /**
     * Decrypts a Base64-encoded AES/CBC cipher text back to its original value.
     * Expects the IV to be the first 16 bytes of the decoded payload.
     *
     * @param cipherText the Base64 string produced by {@link #encrypt}
     * @return the original plain text
     * @throws RuntimeException if decryption fails (wrong key or corrupt data)
     */
    public static String decrypt(String cipherText) {
        if (cipherText == null || cipherText.isEmpty()) return cipherText;
        try {
            byte[] combined = Base64.getDecoder().decode(cipherText);

            // Extract IV (first 16 bytes)
            byte[] iv = new byte[IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            // Extract actual cipher text (remaining bytes)
            byte[] encrypted = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, IV_LENGTH, encrypted, 0, encrypted.length);

            Cipher cipher = Cipher.getInstance(TRANSFORM);
            cipher.init(Cipher.DECRYPT_MODE, getKey(), ivSpec);
            return new String(cipher.doFinal(encrypted), "UTF-8");
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed: " + e.getMessage(), e);
        }
    }

    /**
     * Simple heuristic: checks whether a string looks like a Base64-encoded
     * AES cipher text (length multiple of 4, only Base64 characters).
     *
     * @param text the string to test
     * @return {@code true} if it appears to be encrypted
     */
    public static boolean isEncrypted(String text) {
        if (text == null || text.isEmpty()) return false;
        return text.matches("^[A-Za-z0-9+/]+=*$") && text.length() % 4 == 0;
    }
}
