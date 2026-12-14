package travelagency.dto;

import travelagency.model.Role;

import java.time.LocalDateTime;

/** Пользователь для отображения (без хеша пароля). */
public record UserView(long id, String username, String fullName, Role role, LocalDateTime createdAt) {
}
