package travelagency.dao;

import travelagency.model.Client;

import java.util.List;
import java.util.Optional;

/** Доступ к таблице clients. */
public interface ClientDao {

    Optional<Client> findById(long id);

    /** Поиск по фрагменту ФИО, телефона или номера паспорта (на уровне SQL). Пустой текст - все клиенты. */
    List<Client> search(String text);

    Optional<Client> findByPassport(String passportNumber);

    Client insert(Client client);

    void update(Client client);

    void delete(long id);
}
