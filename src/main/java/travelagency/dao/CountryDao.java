package travelagency.dao;

import travelagency.model.Country;

import java.util.List;
import java.util.Optional;

/** Доступ к справочнику стран. */
public interface CountryDao {

    List<Country> findAll();

    Optional<Country> findById(long id);

    Country insert(Country country);
}
