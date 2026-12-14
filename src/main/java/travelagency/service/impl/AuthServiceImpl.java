package travelagency.service.impl;

import travelagency.dao.UserDao;
import travelagency.dto.NewUserRequest;
import travelagency.dto.UserView;
import travelagency.exception.AuthenticationException;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.DataAccessException;
import travelagency.model.User;
import travelagency.security.AccessGuard;
import travelagency.security.PasswordHasher;
import travelagency.security.UserSession;
import travelagency.service.AuthService;
import travelagency.validation.Validators;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class AuthServiceImpl implements AuthService {

    private static final Logger LOG = Logger.getLogger(AuthServiceImpl.class.getName());
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,30}$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao users;
    private final PasswordHasher hasher;
    private final Clock clock;

    public AuthServiceImpl(UserDao users, PasswordHasher hasher, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
    }

    @Override
    public UserSession login(String username, String password) {
        String login = Validators.requireNotBlank("Логин", username);
        Validators.requireNotBlank("Пароль", password);
        User user = users.findByUsername(login).orElse(null);
        // Одинаковое сообщение для «нет такого пользователя» и «неверный пароль»
        if (user == null || !hasher.verify(password, user.passwordSalt(), user.passwordHash())) {
            LOG.warning("Неудачная попытка входа, логин: " + login);
            throw new AuthenticationException("Неверный логин или пароль");
        }
        LOG.info("Пользователь вошёл в систему: " + user.username() + " (" + user.role() + ")");
        return new UserSession(user.id(), user.username(), user.fullName(), user.role());
    }

    @Override
    public List<UserView> listUsers(UserSession actor) {
        AccessGuard.requireAdmin(actor);
        return users.findAll().stream().map(AuthServiceImpl::toView).toList();
    }

    @Override
    public UserView createUser(UserSession actor, NewUserRequest request) {
        AccessGuard.requireAdmin(actor);
        String username = Validators.requireMatches("Логин", request.username(), USERNAME,
                "Допустимы латинские буквы, цифры и «_», длина 3-30 символов.");
        String fullName = Validators.requireLength("ФИО", request.fullName(), 3, 150);
        String password = Validators.requireNotBlank("Пароль", request.password());
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new travelagency.exception.ValidationException(
                    "Пароль должен содержать не менее " + MIN_PASSWORD_LENGTH + " символов");
        }
        if (request.role() == null) {
            throw new travelagency.exception.ValidationException("Не выбрана роль пользователя");
        }
        if (users.findByUsername(username).isPresent()) {
            throw new BusinessRuleException("Пользователь с логином «" + username + "» уже существует");
        }
        PasswordHasher.HashedPassword hashed = hasher.hash(password);
        try {
            User saved = users.insert(new User(0, username, fullName, request.role(), hashed.hash(),
                    hashed.salt(), LocalDateTime.now(clock)));
            LOG.info("Создан пользователь " + username + " (" + request.role() + "), автор: " + actor.username());
            return toView(saved);
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Пользователь с логином «" + username + "» уже существует");
            }
            throw e;
        }
    }

    private static UserView toView(User user) {
        return new UserView(user.id(), user.username(), user.fullName(), user.role(), user.createdAt());
    }
}
