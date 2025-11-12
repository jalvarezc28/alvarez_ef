package alvarez.ef.org;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * === Password seguro en SQLite (hash + salt con SHA-256) ===
 * Nota:  SHA-256 + salt
 */
public final class SecurityUtil {
    private static final SecureRandom RNG = new SecureRandom();

    public static String generateSalt() {
        byte[] salt = new byte[16];
        RNG.nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    public static String hashPassword(String plain, String saltB64) {
        try {
            byte[] salt = Base64.decode(saltB64, Base64.NO_WRAP);
            byte[] input = (new String(salt, StandardCharsets.ISO_8859_1) + plain)
                    .getBytes(StandardCharsets.UTF_8);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input);
            return Base64.encodeToString(digest, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new RuntimeException("Hash error", e);
        }
    }

    public static boolean verifyPassword(String plain, String saltB64, String hashB64) {
        return hashB64 != null && hashB64.equals(hashPassword(plain, saltB64));
    }
}
