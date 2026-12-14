package travelagency.model;

/** Роль пользователя системы. */
public enum Role {
    ADMIN("Администратор"),
    MANAGER("Менеджер");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
