package travelagency.scheduler;

import travelagency.service.MaintenanceService;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Периодическая фоновая задача (ScheduledExecutorService): автоотмена неоплаченных путёвок
 * и перевод завершившихся туров/путёвок в статус «Завершён».
 */
public final class MaintenanceScheduler implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(MaintenanceScheduler.class.getName());
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 5;

    private final MaintenanceService maintenance;
    private final Duration period;
    private final Clock clock;
    private final ScheduledExecutorService executor;

    public MaintenanceScheduler(MaintenanceService maintenance, Duration period, Clock clock) {
        this.maintenance = maintenance;
        this.period = period;
        this.clock = clock;
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "maintenance-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        executor.scheduleWithFixedDelay(this::runSafely, 5, period.toSeconds(), TimeUnit.SECONDS);
        LOG.info("Планировщик запущен, период: " + period.toSeconds() + " с");
    }

    /** Ошибка в одном запуске не должна останавливать периодическую задачу. */
    private void runSafely() {
        try {
            maintenance.runMaintenance(LocalDateTime.now(clock));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Ошибка фоновой задачи обслуживания", e);
        }
    }

    /** Корректное завершение: ждём окончания текущей задачи, затем останавливаем поток. */
    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            LOG.info("Планировщик остановлен");
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
