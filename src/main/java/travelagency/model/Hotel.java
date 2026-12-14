package travelagency.model;

/** Отель (справочник), принадлежит стране. */
public record Hotel(long id, long countryId, String name, String city, int stars) {

    @Override
    public String toString() {
        return name + " " + "★".repeat(stars) + ", " + city;
    }
}
