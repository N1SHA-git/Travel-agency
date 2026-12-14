package travelagency.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dto.ClientForm;
import travelagency.exception.AccessDeniedException;
import travelagency.exception.BusinessRuleException;
import travelagency.exception.ValidationException;
import travelagency.model.Client;
import travelagency.model.Role;
import travelagency.security.UserSession;
import travelagency.service.impl.ClientServiceImpl;
import travelagency.stub.InMemoryDatabase;
import travelagency.stub.TestData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientServiceTest {

    private InMemoryDatabase db;
    private ClientService service;
    private UserSession manager;

    @BeforeEach
    void setUp() {
        db = new InMemoryDatabase();
        service = new ClientServiceImpl(db.clients(), TestData.CLOCK);
        manager = TestData.session(db, Role.MANAGER);
    }

    private ClientForm validForm() {
        return new ClientForm("Иванов Иван Иванович", "mp1234567", "+375 (29) 111-22-33", "ivanov@mail.com");
    }

    @Test
    @DisplayName("Корректные данные сохраняются, паспорт и телефон нормализуются")
    void createNormalizesData() {
        Client saved = service.create(manager, validForm());
        assertEquals("MP1234567", saved.passportNumber());
        assertEquals("+375291112233", saved.phone());
    }

    @Test
    @DisplayName("Неверный формат телефона отклоняется")
    void invalidPhone() {
        ClientForm form = new ClientForm("Иванов Иван", "MP1234567", "12ab", "ivanov@mail.com");
        assertThrows(ValidationException.class, () -> service.create(manager, form));
    }

    @Test
    @DisplayName("Неверный формат эл. почты отклоняется")
    void invalidEmail() {
        ClientForm form = new ClientForm("Иванов Иван", "MP1234567", "+375291112233", "not-an-email");
        assertThrows(ValidationException.class, () -> service.create(manager, form));
    }

    @Test
    @DisplayName("Неверный номер паспорта отклоняется")
    void invalidPassport() {
        ClientForm form = new ClientForm("Иванов Иван", "1234567", "+375291112233", "ivanov@mail.com");
        assertThrows(ValidationException.class, () -> service.create(manager, form));
    }

    @Test
    @DisplayName("Клиент с таким же паспортом не создаётся повторно")
    void duplicatePassport() {
        service.create(manager, validForm());
        assertThrows(BusinessRuleException.class, () -> service.create(manager, validForm()));
    }

    @Test
    @DisplayName("Без входа в систему операции недоступны")
    void requiresAuthentication() {
        assertThrows(AccessDeniedException.class, () -> service.search(null, ""));
    }

    @Test
    @DisplayName("Нельзя удалить клиента, на которого оформлены путёвки")
    void cannotDeleteClientWithBookings() {
        var hotel = TestData.hotel(db);
        var tour = TestData.tour(db, hotel, 5);
        Client client = TestData.client(db, 1);
        db.bookings().insert(new travelagency.model.Booking(0, tour.id(), client.id(), manager.userId(), 1,
                java.math.BigDecimal.ZERO, new java.math.BigDecimal("1000.00"),
                travelagency.model.BookingStatus.NEW, TestData.now(), null));
        assertThrows(BusinessRuleException.class, () -> service.delete(manager, client.id()));
    }
}
