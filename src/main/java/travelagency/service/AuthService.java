package travelagency.service;

import travelagency.dto.NewUserRequest;
import travelagency.dto.UserView;
import travelagency.security.UserSession;

import java.util.List;

/** Вход в систему и управление пользователями. */
public interface AuthService {

    /** Проверяет логин и пароль, возвращает данные сессии. */
    UserSession login(String username, String password);

    /** Список пользователей (только администратор). */
    List<UserView> listUsers(UserSession actor);

    /** Создание пользователя (только администратор). */
    UserView createUser(UserSession actor, NewUserRequest request);
}
