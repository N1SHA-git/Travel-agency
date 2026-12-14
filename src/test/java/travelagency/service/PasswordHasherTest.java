package travelagency.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.security.PasswordHasher;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    @DisplayName("Правильный пароль проходит проверку")
    void correctPasswordVerifies() {
        PasswordHasher.HashedPassword hashed = hasher.hash("secret123");
        assertTrue(hasher.verify("secret123", hashed.salt(), hashed.hash()));
    }

    @Test
    @DisplayName("Неверный пароль не проходит проверку")
    void wrongPasswordFails() {
        PasswordHasher.HashedPassword hashed = hasher.hash("secret123");
        assertFalse(hasher.verify("secret124", hashed.salt(), hashed.hash()));
    }

    @Test
    @DisplayName("Одинаковые пароли получают разную соль и разный хеш")
    void saltIsUnique() {
        PasswordHasher.HashedPassword a = hasher.hash("same-password");
        PasswordHasher.HashedPassword b = hasher.hash("same-password");
        assertNotEquals(a.salt(), b.salt());
        assertNotEquals(a.hash(), b.hash());
    }
}
