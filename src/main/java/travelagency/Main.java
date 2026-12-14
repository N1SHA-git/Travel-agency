package travelagency;

import travelagency.config.AppConfig;
import travelagency.ui.LoginFrame;
import travelagency.util.AppLogging;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Точка входа в приложение. */
public final class Main {

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load(Path.of("config.properties"));
        AppLogging.configure(config.logDirectory());
        try {
            AppContext context = new AppContext(config);
            // Корректное завершение при закрытии окна или Ctrl+C
            Runtime.getRuntime().addShutdownHook(new Thread(context::close, "app-shutdown"));
            SwingUtilities.invokeLater(() -> {
                useSystemLookAndFeel();
                new LoginFrame(context).setVisible(true);
            });
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Не удалось запустить приложение", e);
            JOptionPane.showMessageDialog(null, "Не удалось запустить приложение:\n" + e.getMessage(),
                    "Ошибка запуска", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void useSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            LOG.log(Level.WARNING, "Системная тема оформления недоступна, используется стандартная", e);
        }
    }
}
