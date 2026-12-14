package travelagency.ui.support;

import travelagency.exception.DataAccessException;
import travelagency.exception.TravelAgencyException;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Единое место показа сообщений пользователю. */
public final class Dialogs {

    private static final Logger LOG = Logger.getLogger(Dialogs.class.getName());

    private Dialogs() {
    }

    /** Ожидаемые ошибки (валидация, бизнес-правила) показываются как есть; технические - логируются. */
    public static void showError(Component parent, Throwable error) {
        if (error instanceof TravelAgencyException && !(error instanceof DataAccessException)) {
            JOptionPane.showMessageDialog(parent, error.getMessage(), "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }
        LOG.log(Level.SEVERE, "Непредвиденная ошибка в интерфейсе", error);
        JOptionPane.showMessageDialog(parent,
                "Произошла ошибка при работе с данными. Подробности записаны в журнал.\n" + error.getMessage(),
                "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Информация", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Подтверждение",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
