package travelagency.dao;

import travelagency.dto.Page;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourView;
import travelagency.model.Tour;

import java.time.LocalDate;
import java.util.Optional;

/** Доступ к таблице tours. */
public interface TourDao {

    Optional<Tour> findById(long id);

    /** Читает тур и блокирует строку до конца транзакции (SELECT ... FOR UPDATE). */
    Optional<Tour> findByIdForUpdate(long id);

    Optional<TourView> findViewById(long id);

    /** Поиск, фильтрация, сортировка и пагинация выполняются в SQL. */
    Page<TourView> search(TourSearchCriteria criteria);

    Tour insert(Tour tour);

    void update(Tour tour);

    void updateSeatsAvailable(long tourId, int seatsAvailable);

    void delete(long id);

    /** Переводит активные туры, которые уже закончились, в статус COMPLETED. Возвращает число изменённых строк. */
    int markFinishedTours(LocalDate today);
}
