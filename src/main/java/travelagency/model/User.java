package travelagency.model;

import java.time.LocalDateTime;

/** Пользователь системы (сотрудник агентства). Пароль хранится только в виде хеша с солью. */
public record User(long id, String username, String fullName, Role role,
                   String passwordHash, String passwordSalt, LocalDateTime createdAt) {
}
