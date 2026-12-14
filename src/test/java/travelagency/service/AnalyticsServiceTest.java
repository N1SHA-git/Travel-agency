package travelagency.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import travelagency.dao.AnalyticsDao;
import travelagency.dto.CountrySalesRow;
import travelagency.dto.ManagerPerformanceRow;
import travelagency.dto.MonthlyRevenueRow;
import travelagency.dto.ReportTable;
import travelagency.dto.ReportType;
import travelagency.exception.AccessDeniedException;
import travelagency.exception.ValidationException;
import travelagency.model.Role;
import travelagency.security.UserSession;
import travelagency.service.impl.AnalyticsServiceImpl;
import travelagency.stub.InMemoryDatabase;
import travelagency.stub.TestData;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnalyticsServiceTest {

    private AnalyticsService service;
    private UserSession admin;
    private UserSession manager;

    @BeforeEach
    void setUp() {
        InMemoryDatabase db = new InMemoryDatabase();
        admin = TestData.session(db, Role.ADMIN);
        manager = TestData.session(db, Role.MANAGER);
        AnalyticsDao stub = new AnalyticsDao() {
            @Override
            public List<CountrySalesRow> salesByCountry(int minBookings) {
                return List.of(new CountrySalesRow("Турция", 3, 7, new BigDecimal("7310.5")));
            }

            @Override
            public List<ManagerPerformanceRow> managerPerformance(int minBookings) {
                return List.of();
            }

            @Override
            public List<MonthlyRevenueRow> monthlyRevenue() {
                return List.of(new MonthlyRevenueRow(2026, 9, 1, new BigDecimal("2000")));
            }
        };
        service = new AnalyticsServiceImpl(stub);
    }

    @Test
    @DisplayName("Отчёты доступны только администратору")
    void managerDenied() {
        assertThrows(AccessDeniedException.class, () -> service.build(manager, ReportType.COUNTRY_SALES, 1));
    }

    @Test
    @DisplayName("Отчёт по странам: числа форматируются с десятичной запятой")
    void countrySalesFormatting() {
        ReportTable table = service.build(admin, ReportType.COUNTRY_SALES, 1);
        assertEquals(List.of("Турция", "3", "7", "7310,50"), table.rows().get(0));
    }

    @Test
    @DisplayName("Отчёт по месяцам: период выводится как ГГГГ-ММ")
    void monthlyFormatting() {
        ReportTable table = service.build(admin, ReportType.MONTHLY_REVENUE, 0);
        assertEquals("2026-09", table.rows().get(0).get(0));
    }

    @Test
    @DisplayName("Отрицательный порог HAVING отклоняется")
    void negativeThreshold() {
        assertThrows(ValidationException.class, () -> service.build(admin, ReportType.COUNTRY_SALES, -1));
    }
}
