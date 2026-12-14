package travelagency.ui.support;

import travelagency.exception.TravelAgencyException;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Помощники для небольших диалоговых форм ввода. */
public final class Forms {

    private Forms() {
    }

    /** Панель «подпись - поле» в две колонки. */
    public static final class Builder {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int row;

        public Builder add(String label, JComponent field) {
            GridBagConstraints l = new GridBagConstraints();
            l.gridx = 0;
            l.gridy = row;
            l.anchor = GridBagConstraints.WEST;
            l.insets = new Insets(4, 4, 4, 8);
            panel.add(new JLabel(label), l);
            GridBagConstraints f = new GridBagConstraints();
            f.gridx = 1;
            f.gridy = row;
            f.weightx = 1;
            f.fill = GridBagConstraints.HORIZONTAL;
            f.insets = new Insets(4, 0, 4, 4);
            panel.add(field, f);
            row++;
            return this;
        }

        public JPanel build() {
            return panel;
        }
    }

    /**
     * Показывает форму, пока данные не будут приняты. Если сервис выбросил ожидаемое исключение
     * (валидация, бизнес-правило), сообщение показывается, а форма открывается снова с теми же значениями.
     *
     * @return true, если данные приняты; false, если пользователь нажал «Отмена»
     */
    public static boolean showUntilAccepted(Component parent, String title, JPanel form, Runnable submit) {
        while (true) {
            int answer = JOptionPane.showConfirmDialog(parent, form, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return false;
            }
            try {
                submit.run();
                return true;
            } catch (TravelAgencyException e) {
                Dialogs.showError(parent, e);
            }
        }
    }
}
