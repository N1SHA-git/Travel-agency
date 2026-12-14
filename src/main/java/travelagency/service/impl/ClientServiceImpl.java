package travelagency.service.impl;

import travelagency.dao.ClientDao;
import travelagency.dto.ClientForm;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.DataAccessException;
import travelagency.exception.EntityNotFoundException;
import travelagency.model.Client;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.ClientService;
import travelagency.validation.Validators;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class ClientServiceImpl implements ClientService {

    private static final Logger LOG = Logger.getLogger(ClientServiceImpl.class.getName());
    private static final Pattern FULL_NAME = Pattern.compile("^\\p{L}[\\p{L} .'-]{1,149}$");
    private static final Pattern PASSPORT = Pattern.compile("^[A-Z]{2}\\d{7}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?\\d{9,15}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final ClientDao clients;
    private final Clock clock;

    public ClientServiceImpl(ClientDao clients, Clock clock) {
        this.clients = clients;
        this.clock = clock;
    }

    @Override
    public List<Client> search(UserSession actor, String text) {
        AccessGuard.requireAuthenticated(actor);
        return clients.search(text);
    }

    @Override
    public Client create(UserSession actor, ClientForm form) {
        AccessGuard.requireAuthenticated(actor);
        Client prepared = validate(form, 0, null);
        Client saved = clients.insert(prepared);
        LOG.info("Добавлен клиент id=" + saved.id() + ", автор: " + actor.username());
        return saved;
    }

    @Override
    public Client update(UserSession actor, long id, ClientForm form) {
        AccessGuard.requireAuthenticated(actor);
        Client existing = clients.findById(id).orElseThrow(() -> new EntityNotFoundException("Клиент", id));
        Client prepared = validate(form, id, existing.createdAt());
        clients.update(prepared);
        LOG.info("Изменён клиент id=" + id + ", автор: " + actor.username());
        return prepared;
    }

    @Override
    public void delete(UserSession actor, long id) {
        AccessGuard.requireAuthenticated(actor);
        clients.findById(id).orElseThrow(() -> new EntityNotFoundException("Клиент", id));
        try {
            clients.delete(id);
            LOG.info("Удалён клиент id=" + id + ", автор: " + actor.username());
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new BusinessRuleException("Нельзя удалить клиента: на него оформлены путёвки");
            }
            throw e;
        }
    }

    private Client validate(ClientForm form, long id, LocalDateTime createdAt) {
        String fullName = Validators.requireMatches("ФИО", form.fullName(), FULL_NAME,
                "Только буквы, пробелы, точка, дефис и апостроф.");
        String passport = Validators.requireNotBlank("Номер паспорта", form.passportNumber())
                .replace(" ", "").toUpperCase(Locale.ROOT);
        Validators.requireMatches("Номер паспорта", passport, PASSPORT,
                "Две латинские буквы и 7 цифр, например MP1234567.");
        String phone = Validators.requireNotBlank("Телефон", form.phone()).replaceAll("[\\s()-]", "");
        Validators.requireMatches("Телефон", phone, PHONE, "От 9 до 15 цифр, можно с «+» в начале.");
        String email = Validators.requireMatches("Эл. почта", form.email(), EMAIL, "Пример: name@mail.com.");

        clients.findByPassport(passport).ifPresent(other -> {
            if (other.id() != id) {
                throw new BusinessRuleException("Клиент с паспортом " + passport + " уже зарегистрирован");
            }
        });
        return new Client(id, fullName, passport, phone, email,
                createdAt != null ? createdAt : LocalDateTime.now(clock));
    }
}
