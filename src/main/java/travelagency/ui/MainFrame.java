package travelagency.ui;

import travelagency.AppContext;
import travelagency.security.UserSession;
import travelagency.ui.panel.BookingPanel;
import travelagency.ui.panel.ClientPanel;
import travelagency.ui.panel.ContractPanel;
import travelagency.ui.panel.ReportPanel;
import travelagency.ui.panel.TourPanel;
import travelagency.ui.panel.UserPanel;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;

/** Главное окно: набор вкладок зависит от роли пользователя. */
public final class MainFrame extends JFrame {

    public MainFrame(AppContext context, UserSession session, LoginFrame loginFrame) {
        super("Туристическое агентство");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Туры", new TourPanel(context, session));
        tabs.addTab("Клиенты", new ClientPanel(context, session));
        tabs.addTab("Журнал путёвок", new BookingPanel(context, session));
        tabs.addTab("Договоры", new ContractPanel(context, session));
        if (session.isAdmin()) {
            tabs.addTab("Отчёты", new ReportPanel(context, session));
            tabs.addTab("Пользователи", new UserPanel(context, session));
        }
        // При переключении вкладки данные перечитываются
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof Refreshable r) {
                r.refresh();
            }
        });

        JLabel who = new JLabel("Пользователь: " + session.fullName() + " (" + session.role() + ")");
        JButton logout = new JButton("Выйти");
        logout.addActionListener(e -> {
            dispose();
            loginFrame.setVisible(true);
        });
        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        top.add(who, BorderLayout.WEST);
        top.add(logout, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        setPreferredSize(new Dimension(1180, 700));
        pack();
        setLocationRelativeTo(null);
        ((Refreshable) tabs.getComponentAt(0)).refresh();
    }
}
