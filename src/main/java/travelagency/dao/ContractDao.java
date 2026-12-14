package travelagency.dao;

import travelagency.dto.ContractView;
import travelagency.model.Contract;
import travelagency.model.ContractStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Доступ к таблице contracts. */
public interface ContractDao {

    Contract insert(Contract contract);

    Optional<Contract> findByBookingId(long bookingId);

    Optional<ContractView> findViewById(long id);

    /** Поиск договоров по номеру или ФИО клиента (SQL LIKE), новые сверху. */
    List<ContractView> search(String text);

    void updateStatus(long id, ContractStatus status, LocalDate signedDate);
}
