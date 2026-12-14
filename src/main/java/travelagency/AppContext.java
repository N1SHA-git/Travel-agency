package travelagency;

import travelagency.config.AppConfig;
import travelagency.dao.jdbc.DatabaseInitializer;
import travelagency.dao.jdbc.DriverManagerConnectionSource;
import travelagency.dao.jdbc.JdbcAnalyticsDao;
import travelagency.dao.jdbc.JdbcDaoContext;
import travelagency.dao.jdbc.JdbcTransactionRunner;
import travelagency.scheduler.MaintenanceScheduler;
import travelagency.security.PasswordHasher;
import travelagency.service.AnalyticsService;
import travelagency.service.AuthService;
import travelagency.service.BookingService;
import travelagency.service.CatalogService;
import travelagency.service.ClientService;
import travelagency.service.ContractService;
import travelagency.service.ExportService;
import travelagency.service.TourService;
import travelagency.service.export.CsvExportService;
import travelagency.service.impl.AnalyticsServiceImpl;
import travelagency.service.impl.AuthServiceImpl;
import travelagency.service.impl.BookingServiceImpl;
import travelagency.service.impl.CatalogServiceImpl;
import travelagency.service.impl.ClientServiceImpl;
import travelagency.service.impl.ContractServiceImpl;
import travelagency.service.impl.DefaultPricingService;
import travelagency.service.impl.TourServiceImpl;

import java.time.Clock;

/**
 * Единая точка сборки приложения (ручное внедрение зависимостей через конструкторы).
 * Здесь создаются все DAO, сервисы и планировщик; больше нигде зависимости не создаются.
 */
public final class AppContext implements AutoCloseable {

    private final AuthService authService;
    private final ClientService clientService;
    private final CatalogService catalogService;
    private final TourService tourService;
    private final BookingService bookingService;
    private final ContractService contractService;
    private final AnalyticsService analyticsService;
    private final ExportService exportService;
    private final MaintenanceScheduler scheduler;

    public AppContext(AppConfig config) {
        Clock clock = Clock.systemDefaultZone();
        DriverManagerConnectionSource source =
                new DriverManagerConnectionSource(config.dbUrl(), config.dbUser(), config.dbPassword());
        new DatabaseInitializer(source).initialize();

        JdbcDaoContext dao = new JdbcDaoContext(source);
        JdbcTransactionRunner transactions = new JdbcTransactionRunner(source);

        this.authService = new AuthServiceImpl(dao.users(), new PasswordHasher(), clock);
        this.clientService = new ClientServiceImpl(dao.clients(), clock);
        this.catalogService = new CatalogServiceImpl(dao.countries(), dao.hotels());
        this.tourService = new TourServiceImpl(dao.tours(), dao.hotels(), transactions, clock);
        BookingServiceImpl bookings = new BookingServiceImpl(transactions, dao.bookings(), dao.tours(),
                new DefaultPricingService(), config.unpaidBookingTtl(), clock);
        this.bookingService = bookings;
        this.contractService = new ContractServiceImpl(dao.contracts());
        this.analyticsService = new AnalyticsServiceImpl(new JdbcAnalyticsDao(source));
        this.exportService = new CsvExportService(dao.contracts(), dao.bookings());

        this.scheduler = new MaintenanceScheduler(bookings, config.schedulerPeriod(), clock);
        this.scheduler.start();
    }

    public AuthService authService() {
        return authService;
    }

    public ClientService clientService() {
        return clientService;
    }

    public CatalogService catalogService() {
        return catalogService;
    }

    public TourService tourService() {
        return tourService;
    }

    public BookingService bookingService() {
        return bookingService;
    }

    public ContractService contractService() {
        return contractService;
    }

    public AnalyticsService analyticsService() {
        return analyticsService;
    }

    public ExportService exportService() {
        return exportService;
    }

    /** Graceful shutdown: останавливает планировщик. */
    @Override
    public void close() {
        scheduler.close();
    }
}
