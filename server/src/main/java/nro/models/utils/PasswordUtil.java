package nro.models.utils;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2$";
    private static final int DEFAULT_ITERATIONS = 100_000;
    private static final int SALT_BYTES = 8; // 16 lowercase hex chars
    private static final int HASH_BITS = 256; // 32 bytes = 64 lowercase hex chars

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordUtil() {
    }

    /**
     * Hash password matching web/app/Services/AuthService.php:
     * pbkdf2$100000$<16_hex_salt>$<64_hex_hash>
     * Uses UTF-8 bytes of the hex salt string (16 ASCII bytes), matching PHP hash_pbkdf2().
     */
    public static String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password must not be null");
        }
        byte[] saltRaw = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(saltRaw);
        String saltHex = HEX.formatHex(saltRaw);
        byte[] derived = deriveKey(password, saltHex, DEFAULT_ITERATIONS, HASH_BITS);
        return PREFIX + DEFAULT_ITERATIONS + "$" + saltHex + "$" + HEX.formatHex(derived);
    }

    public static boolean verifyPassword(String inputPassword, String storedPassword) {
        if (inputPassword == null || storedPassword == null) {
            return false;
        }
        if (storedPassword.startsWith(PREFIX)) {
            String[] parts = storedPassword.split("\\$", -1);
            if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
                return false;
            }
            final int iterations;
            try {
                iterations = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ex) {
                return false;
            }
            String saltHex = parts[2];
            String expectedHex = parts[3];
            if (iterations < 1000 || saltHex.isEmpty()) {
                return false;
            }
            int expectedLen = expectedHex.length();
            if (expectedLen != 32 && expectedLen != 64) {
                return false;
            }
            final byte[] expectedBytes;
            try {
                expectedBytes = HEX.parseHex(expectedHex);
            } catch (IllegalArgumentException ex) {
                return false;
            }
            int keyLengthBits = expectedBytes.length * 8;
            byte[] actualBytes = deriveKey(inputPassword, saltHex, iterations, keyLengthBits);
            return MessageDigest.isEqual(expectedBytes, actualBytes);
        }
        return MessageDigest.isEqual(
                storedPassword.getBytes(StandardCharsets.UTF_8),
                inputPassword.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] deriveKey(String password, String saltUtf8, int iterations, int keyLengthBits) {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                saltUtf8.getBytes(StandardCharsets.UTF_8),
                iterations,
                keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
