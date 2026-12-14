package travelagency.service;

import travelagency.dto.ClientForm;
import travelagency.model.Client;
import travelagency.security.UserSession;

import java.util.List;

/** Работа с клиентами агентства. Доступна обеим ролям. */
public interface ClientService {

    List<Client> search(UserSession actor, String text);

    Client create(UserSession actor, ClientForm form);

    Client update(UserSession actor, long id, ClientForm form);

    void delete(UserSession actor, long id);
}
