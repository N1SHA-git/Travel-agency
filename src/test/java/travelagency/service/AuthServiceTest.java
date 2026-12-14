package travelagency.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dto.NewUserRequest;
import travelagency.dto.UserView;
import travelagency.exception.AccessDeniedException;
import travelagency.exception.AuthenticationException;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.ValidationException;
import travelagency.model.Role;
import travelagency.model.User;
import travelagency.security.PasswordHasher;
import travelagency.security.UserSession;
import travelagency.service.impl.AuthServiceImpl;
import travelagency.stub.InMemoryDatabase;
import travelagency.stub.TestData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private InMemoryDatabase db;
    private PasswordHasher hasher;
    private AuthService auth;
    private UserSession admin;

    @BeforeEach
    void setUp() {
        db = new InMemoryDatabase();
        hasher = new PasswordHasher();
        auth = new AuthServiceImpl(db.users(), hasher, TestData.CLOCK);
        PasswordHasher.HashedPassword hashed = hasher.hash("admin123");
        User user = db.users().insert(new User(0, "admin", "Администратор", Role.ADMIN, hashed.hash(),
                hashed.salt(), TestData.now()));
        admin = new UserSession(user.id(), "admin", "Администратор", Role.ADMIN);
    }

    @Test
    @DisplayName("Вход с верным паролем возвращает сессию с ролью")
    void loginSuccess() {
        UserSession session = auth.login("admin", "admin123");
        assertEquals(Role.ADMIN, session.role());
        assertEquals("admin", session.username());
    }

    @Test
    @DisplayName("Неверный пароль и неизвестный логин дают одинаковое сообщение")
    void loginFailureMessagesAreIdentical() {
        AuthenticationException wrongPassword =
                assertThrows(AuthenticationException.class, () -> auth.login("admin", "wrong"));
        AuthenticationException unknownUser =
                assertThrows(AuthenticationException.class, () -> auth.login("nobody", "admin123"));
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    @DisplayName("Пустой логин отклоняется валидацией")
    void blankLoginRejected() {
        assertThrows(ValidationException.class, () -> auth.login("  ", "x"));
    }

    @Test
    @DisplayName("Пароль нового пользователя хранится как хеш с солью")
    void createdUserPasswordIsHashed() {
        UserView created = auth.createUser(admin, new NewUserRequest("manager1", "Иван Петров", "pass1234", Role.MANAGER));
        User stored = db.users().findById(created.id()).orElseThrow();
        assertTrue(!stored.passwordHash().contains("pass1234"));
        assertTrue(hasher.verify("pass1234", stored.passwordSalt(), stored.passwordHash()));
    }

    @Test
    @DisplayName("Создавать пользователей может только администратор")
    void managerCannotCreateUsers() {
        UserSession manager = TestData.session(db, Role.MANAGER);
        assertThrows(AccessDeniedException.class,
                () -> auth.createUser(manager, new NewUserRequest("x_user", "Имя Фамилия", "pass1234", Role.MANAGER)));
    }

    @Test
    @DisplayName("Дублирование логина запрещено")
    void duplicateUsernameRejected() {
        assertThrows(BusinessRuleException.class,
                () -> auth.createUser(admin, new NewUserRequest("admin", "Другой Админ", "pass1234", Role.ADMIN)));
    }

    @Test
    @DisplayName("Слишком короткий пароль и неверный формат логина отклоняются")
    void weakPasswordAndBadLogin() {
        assertThrows(ValidationException.class,
                () -> auth.createUser(admin, new NewUserRequest("user_1", "Имя Фамилия", "123", Role.MANAGER)));
        assertThrows(ValidationException.class,
                () -> auth.createUser(admin, new NewUserRequest("bad login!", "Имя Фамилия", "pass1234", Role.MANAGER)));
    }
}
