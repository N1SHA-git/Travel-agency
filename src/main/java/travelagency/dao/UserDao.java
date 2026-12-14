package travelagency.dao;

import travelagency.model.User;

import java.util.List;
import java.util.Optional;

/** Доступ к таблице users. */
public interface UserDao {

    Optional<User> findByUsername(String username);

    Optional<User> findById(long id);

    List<User> findAll();

    /** Сохраняет нового пользователя и возвращает его с присвоенным id. */
    User insert(User user);
}
