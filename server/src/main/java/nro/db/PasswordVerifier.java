package nro.db;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Xác thực và băm mật khẩu khớp 100% với `NgocRongBaKhi/web/app/Services/AuthService.php`.
 * Hỗ trợ PBKDF2-HMAC-SHA256 (`pbkdf2$<iter>$<hex_salt>$<hex_hash>`) và fallback plaintext cũ (constant-time).
 */
public final class PasswordVerifier {

    private static final String PBKDF2_PREFIX = "pbkdf2$";
    private static final int DEFAULT_ITERATIONS = 100_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordVerifier() {
    }

    public static String hashPbkdf2(String plainPassword) {
        return hashPbkdf2(plainPassword, DEFAULT_ITERATIONS);
    }

    public static String hashPbkdf2(String plainPassword, int iterations) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty");
        }
        int safeIter = Math.max(10_000, iterations);
        byte[] saltBytes = new byte[8]; // 16 hex chars, khớp AuthService.php
        RANDOM.nextBytes(saltBytes);
        String saltHex = HEX.formatHex(saltBytes);
        byte[] derived = pbkdf2Sha256(plainPassword, saltHex, safeIter, 32);
        return PBKDF2_PREFIX + safeIter + "$" + saltHex + "$" + HEX.formatHex(derived);
    }

    public static boolean verify(String inputPassword, String storedPassword) {
        if (inputPassword == null || storedPassword == null || storedPassword.isEmpty()) {
            return false;
        }
        if (storedPassword.startsWith(PBKDF2_PREFIX)) {
            return verifyPbkdf2(inputPassword, storedPassword);
        }
        if (storedPassword.startsWith("$2y$")
                || storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$argon2")) {
            // Tài khoản cũ dùng bcrypt/argon2 cần đăng nhập lại trên Web để tự rehash sang PBKDF2
            return false;
        }
        return MessageDigest.isEqual(
                storedPassword.getBytes(StandardCharsets.UTF_8),
                inputPassword.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static boolean verifyPbkdf2(String inputPassword, String stored) {
        String[] parts = stored.split("\\$");
        if (parts.length != 4) {
            return false;
        }
        int iterations;
        try {
            iterations = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        String salt = parts[2];
        String expectedHex = parts[3];
        int hexLen = expectedHex.length();
        if (iterations < 1_000 || salt.isEmpty() || (hexLen != 32 && hexLen != 64)) {
            return false;
        }
        byte[] expectedBytes;
        try {
            expectedBytes = HEX.parseHex(expectedHex);
        } catch (IllegalArgumentException e) {
            return false;
        }
        byte[] computed = pbkdf2Sha256(inputPassword, salt, iterations, expectedBytes.length);
        return MessageDigest.isEqual(expectedBytes, computed);
    }

    private static byte[] pbkdf2Sha256(String password, String saltUtf8, int iterations, int keyLengthBytes) {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                saltUtf8.getBytes(StandardCharsets.UTF_8),
                iterations,
                keyLengthBytes * 8
        );
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable in JVM", e);
        } finally {
            spec.clearPassword();
        }
    }
}
