package travelagency.service;

import travelagency.dto.HotelForm;
import travelagency.model.Country;
import travelagency.model.Hotel;
import travelagency.security.UserSession;

import java.util.List;

/** Справочники: страны и отели. Просмотр - всем, изменение - администратору. */
public interface CatalogService {

    List<Country> listCountries(UserSession actor);

    List<Hotel> listHotels(UserSession actor, Long countryId);

    Country createCountry(UserSession actor, String name, String isoCode);

    Hotel createHotel(UserSession actor, HotelForm form);
}
