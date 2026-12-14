package travelagency.service.export;

import travelagency.dao.BookingDao;
import travelagency.dao.ContractDao;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingView;
import travelagency.dto.ContractView;
import travelagency.dto.Page;
import travelagency.dto.ReportTable;
import travelagency.exception.EntityNotFoundException;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.ExportService;
import travelagency.util.CsvWriter;
import travelagency.util.Money;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** Экспорт договора, журнала путёвок и отчётов в CSV (UTF-8 с BOM, разделитель «;»). */
public final class CsvExportService implements ExportService {

    private static final Logger LOG = Logger.getLogger(CsvExportService.class.getName());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final int EXPORT_PAGE_SIZE = 500;

    private final ContractDao contracts;
    private final BookingDao bookings;

    public CsvExportService(ContractDao contracts, BookingDao bookings) {
        this.contracts = contracts;
        this.bookings = bookings;
    }

    @Override
    public void exportContract(UserSession actor, long contractId, Path target) {
        AccessGuard.requireAuthenticated(actor);
        ContractView c = contracts.findViewById(contractId)
                .orElseThrow(() -> new EntityNotFoundException("Договор", contractId));
        List<List<String>> rows = List.of(
                List.of("Поле", "Значение"),
                List.of("Номер договора", c.number()),
                List.of("Статус", c.status().toString()),
                List.of("Клиент", c.clientName()),
                List.of("Паспорт", c.passportNumber()),
                List.of("Страна", c.country()),
                List.of("Отель", c.hotel()),
                List.of("Дата начала тура", c.startDate().format(DATE)),
                List.of("Дата окончания тура", c.endDate().format(DATE)),
                List.of("Количество туристов", String.valueOf(c.personsCount())),
                List.of("Сумма договора", Money.plain(c.amount())),
                List.of("Дата подписания", c.signedDate() == null ? "" : c.signedDate().format(DATE)),
                List.of("Дата составления", c.createdAt().format(DATE_TIME)));
        CsvWriter.write(target, rows);
        LOG.info("Экспортирован договор " + c.number() + " в " + target);
    }

    @Override
    public void exportBookings(UserSession actor, BookingSearchCriteria criteria, Path target) {
        AccessGuard.requireAuthenticated(actor);
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("№", "Клиент", "Страна", "Отель", "Начало", "Окончание", "Туристов",
                "Скидка, %", "Сумма", "Статус", "Менеджер", "Оформлена", "Договор"));
        int pageNumber = 0;
        Page<BookingView> page;
        do {
            page = bookings.search(criteria.withPageSize(pageNumber, EXPORT_PAGE_SIZE));
            for (BookingView b : page.items()) {
                rows.add(List.of(String.valueOf(b.id()), b.clientName(), b.country(), b.hotel(),
                        b.startDate().format(DATE), b.endDate().format(DATE), String.valueOf(b.personsCount()),
                        Money.plain(b.discountPercent()), Money.plain(b.totalPrice()), b.status().toString(),
                        b.managerName(), b.createdAt().format(DATE_TIME), b.contractNumber()));
            }
            pageNumber++;
        } while (pageNumber < page.totalPages());
        CsvWriter.write(target, rows);
        LOG.info("Экспортирован журнал путёвок (" + (rows.size() - 1) + " строк) в " + target);
    }

    @Override
    public void exportReport(UserSession actor, ReportTable table, Path target) {
        AccessGuard.requireAdmin(actor);
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of(table.title()));
        rows.add(table.columns());
        rows.addAll(table.rows());
        CsvWriter.write(target, rows);
        LOG.info("Экспортирован отчёт «" + table.title() + "» в " + target);
    }
}
