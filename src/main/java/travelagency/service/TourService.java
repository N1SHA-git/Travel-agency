package travelagency.service;

import travelagency.dto.Page;
import travelagency.dto.TourForm;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourView;
import travelagency.security.UserSession;

/** База туров. Просмотр и поиск - всем, изменение - администратору. */
public interface TourService {

    Page<TourView> search(UserSession actor, TourSearchCriteria criteria);

    TourView create(UserSession actor, TourForm form);

    TourView update(UserSession actor, TourForm form);

    void delete(UserSession actor, long tourId);
}
