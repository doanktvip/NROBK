package nro.db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordVerifierTest {

    @Test
    void verifiesWebPbkdf2Sha256HashFormat() {
        String hash = PasswordVerifier.hashPbkdf2("MatKhauManh@2026");

        assertTrue(hash.startsWith("pbkdf2$100000$"));
        assertEqualsLength(hash);
        assertTrue(PasswordVerifier.verify("MatKhauManh@2026", hash));
        assertFalse(PasswordVerifier.verify("SaiMatKhau", hash));
        assertFalse(PasswordVerifier.verify("", hash));
    }

    @Test
    void supportsLegacyPlaintextFallbackAndRejectsInvalidInputs() {
        assertTrue(PasswordVerifier.verify("123456", "123456"));
        assertFalse(PasswordVerifier.verify("123457", "123456"));
        assertFalse(PasswordVerifier.verify(null, "123456"));
        assertFalse(PasswordVerifier.verify("123456", null));
        assertFalse(PasswordVerifier.verify("123456", ""));
        assertFalse(PasswordVerifier.verify("123456", "pbkdf2$invalid$salt$hash"));
    }

    private static void assertEqualsLength(String hash) {
        String[] parts = hash.split("\\$");
        assertTrue(parts.length == 4);
        assertTrue(parts[2].length() == 16);
        assertTrue(parts[3].length() == 64);
    }
}
