package travelagency.service;

import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.ReportTable;
import travelagency.security.UserSession;

import java.nio.file.Path;

/** Экспорт в CSV (UTF-8 с BOM, разделитель «;»). */
public interface ExportService {

    void exportContract(UserSession actor, long contractId, Path target);

    void exportBookings(UserSession actor, BookingSearchCriteria criteria, Path target);

    void exportReport(UserSession actor, ReportTable table, Path target);
}
