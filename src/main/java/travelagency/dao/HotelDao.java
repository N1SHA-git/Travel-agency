package travelagency.dao;

import travelagency.model.Hotel;

import java.util.List;
import java.util.Optional;

/** Доступ к справочнику отелей. */
public interface HotelDao {

    /** Отели указанной страны; если countryId == null - все отели. */
    List<Hotel> findByCountry(Long countryId);

    Optional<Hotel> findById(long id);

    Hotel insert(Hotel hotel);
}
