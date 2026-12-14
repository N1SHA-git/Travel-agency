package travelagency.dto;

import travelagency.model.Role;

/** Данные для создания пользователя (пароль в открытом виде существует только до хеширования). */
public record NewUserRequest(String username, String fullName, String password, Role role) {
}
