package travelagency.security;

import travelagency.model.Role;

/**
 * Данные вошедшего пользователя. Создаётся при входе и явно передаётся в сервисы
 * (никакого глобального статического «currentUser»).
 */
public record UserSession(long userId, String username, String fullName, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
