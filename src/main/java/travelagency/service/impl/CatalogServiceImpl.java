package travelagency.service.impl;

import travelagency.dao.CountryDao;
import travelagency.dao.HotelDao;
import travelagency.dto.HotelForm;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.DataAccessException;
import travelagency.exception.EntityNotFoundException;
import travelagency.model.Country;
import travelagency.model.Hotel;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.CatalogService;
import travelagency.validation.Validators;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class CatalogServiceImpl implements CatalogService {

    private static final Logger LOG = Logger.getLogger(CatalogServiceImpl.class.getName());
    private static final Pattern ISO_CODE = Pattern.compile("^[A-Z]{2,3}$");

    private final CountryDao countries;
    private final HotelDao hotels;

    public CatalogServiceImpl(CountryDao countries, HotelDao hotels) {
        this.countries = countries;
        this.hotels = hotels;
    }

    @Override
    public List<Country> listCountries(UserSession actor) {
        AccessGuard.requireAuthenticated(actor);
        return countries.findAll();
    }

    @Override
    public List<Hotel> listHotels(UserSession actor, Long countryId) {
        AccessGuard.requireAuthenticated(actor);
        return hotels.findByCountry(countryId);
    }

    @Override
    public Country createCountry(UserSession actor, String name, String isoCode) {
        AccessGuard.requireAdmin(actor);
        String countryName = Validators.requireLength("Название страны", name, 2, 100);
        String iso = Validators.requireNotBlank("Код страны", isoCode).toUpperCase(Locale.ROOT);
        Validators.requireMatches("Код страны", iso, ISO_CODE, "2-3 латинские буквы, например TR.");
        try {
            Country saved = countries.insert(new Country(0, countryName, iso));
            LOG.info("Добавлена страна " + countryName + ", автор: " + actor.username());
            return saved;
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Страна с таким названием или кодом уже есть в справочнике");
            }
            throw e;
        }
    }

    @Override
    public Hotel createHotel(UserSession actor, HotelForm form) {
        AccessGuard.requireAdmin(actor);
        String name = Validators.requireLength("Название отеля", form.name(), 2, 150);
        String city = Validators.requireLength("Город", form.city(), 2, 100);
        Validators.requireRange("Количество звёзд", form.stars(), 1, 5);
        countries.findById(form.countryId()).orElseThrow(() -> new EntityNotFoundException("Страна", form.countryId()));
        try {
            Hotel saved = hotels.insert(new Hotel(0, form.countryId(), name, city, form.stars()));
            LOG.info("Добавлен отель " + name + ", автор: " + actor.username());
            return saved;
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Такой отель в этой стране уже есть в справочнике");
            }
            throw e;
        }
    }
}
