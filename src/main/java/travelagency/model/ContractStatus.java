package travelagency.model;

/** Статус договора с клиентом. */
public enum ContractStatus {
    DRAFT("Черновик"),
    SIGNED("Подписан"),
    TERMINATED("Расторгнут");

    private final String title;

    ContractStatus(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
