package travelagency.service;

import travelagency.dto.MaintenanceResult;

import java.time.LocalDateTime;

/** Фоновое обслуживание данных, запускается планировщиком (без участия пользователя). */
public interface MaintenanceService {

    /**
     * Отменяет просроченные неоплаченные путёвки, завершает оплаченные путёвки прошедших туров
     * и переводит закончившиеся туры в статус «Завершён».
     */
    MaintenanceResult runMaintenance(LocalDateTime now);
}
