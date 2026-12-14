package travelagency.model;

/** Страна (справочник). */
public record Country(long id, String name, String isoCode) {

    @Override
    public String toString() {
        return name;
    }
}
