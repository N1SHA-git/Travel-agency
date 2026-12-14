package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.NewUserRequest;
import travelagency.dto.UserView;
import travelagency.model.Role;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Formats;
import travelagency.ui.support.Forms;
import travelagency.ui.support.RecordTableModel;
import travelagency.ui.support.Tables;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Вкладка «Пользователи» (администратор): список сотрудников и создание новых учётных записей. */
public final class UserPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final UserSession session;
    private final RecordTableModel<UserView> model = new RecordTableModel<>(List.of(
            new RecordTableModel.Column<>("Логин", UserView::username),
            new RecordTableModel.Column<>("ФИО", UserView::fullName),
            new RecordTableModel.Column<>("Роль", UserView::role),
            new RecordTableModel.Column<>("Создан", u -> Formats.dateTime(u.createdAt()))));
    private final JTable table = new JTable(model);

    public UserPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setRowHeight(24);
        Tables.setWidths(table, 110, 200, 120, 130);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton add = new JButton("Добавить пользователя");
        add.addActionListener(e -> openForm());
        bottom.add(add);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        BackgroundRunner.run(this, () -> context.authService().listUsers(session), model::setRows);
    }

    private void openForm() {
        JTextField username = new JTextField(18);
        JTextField fullName = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        role.setSelectedItem(Role.MANAGER);
        JPanel form = new Forms.Builder()
                .add("Логин:", username)
                .add("ФИО:", fullName)
                .add("Пароль:", password)
                .add("Роль:", role)
                .build();
        boolean ok = Forms.showUntilAccepted(this, "Новый пользователь", form, () ->
                context.authService().createUser(session, new NewUserRequest(username.getText(),
                        fullName.getText(), new String(password.getPassword()), (Role) role.getSelectedItem())));
        if (ok) {
            refresh();
        }
    }
}
