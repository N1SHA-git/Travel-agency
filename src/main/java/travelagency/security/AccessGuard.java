package travelagency.security;

import travelagency.exception.AccessDeniedException;

/** Проверки прав доступа. Выполняются на уровне сервисов (Java-код), а не в интерфейсе. */
public final class AccessGuard {

    private AccessGuard() {
    }

    public static void requireAuthenticated(UserSession actor) {
        if (actor == null) {
            throw new AccessDeniedException("Необходимо войти в систему");
        }
    }

    public static void requireAdmin(UserSession actor) {
        requireAuthenticated(actor);
        if (!actor.isAdmin()) {
            throw new AccessDeniedException("Операция доступна только администратору");
        }
    }
}
