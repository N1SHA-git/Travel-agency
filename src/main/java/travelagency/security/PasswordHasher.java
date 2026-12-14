package travelagency.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Хеширование паролей средствами JDK: PBKDF2WithHmacSHA256 + уникальная соль (SecureRandom).
 * В базе хранятся хеш и соль (Base64), пароль в открытом виде не сохраняется.
 */
public final class PasswordHasher {

    /** Число итераций PBKDF2. Если изменить - ранее сохранённые хеши перестанут подходить. */
    public static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final SecureRandom random = new SecureRandom();

    /** Хеш и соль в виде Base64-строк. */
    public record HashedPassword(String hash, String salt) {
    }

    public HashedPassword hash(String password) {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        random.nextBytes(salt);
        byte[] hash = derive(password, salt);
        return new HashedPassword(Base64.getEncoder().encodeToString(hash),
                Base64.getEncoder().encodeToString(salt));
    }

    public boolean verify(String password, String saltBase64, String expectedHashBase64) {
        byte[] salt = Base64.getDecoder().decode(saltBase64);
        byte[] expected = Base64.getDecoder().decode(expectedHashBase64);
        byte[] actual = derive(password, salt);
        // Сравнение за постоянное время, чтобы нельзя было подобрать хеш по времени ответа
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Алгоритм " + ALGORITHM + " недоступен в этой JVM", e);
        } finally {
            spec.clearPassword();
        }
    }
}
