package travelagency.ui.support;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Выполнение тяжёлых операций (запросы к БД, экспорт) в фоновом потоке через SwingWorker,
 * чтобы интерфейс не «зависал». Результат передаётся обратно в поток интерфейса (EDT).
 */
public final class BackgroundRunner {

    private BackgroundRunner() {
    }

    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onSuccess) {
        run(parent, work, onSuccess, () -> { });
    }

    /** То же, но с обработчиком неудачи (например, чтобы снова включить кнопку). */
    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onSuccess, Runnable onFailure) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    onFailure.run();
                    Dialogs.showError(parent, e.getCause());
                }
            }
        }.execute();
    }
}
