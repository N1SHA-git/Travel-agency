package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.ClientForm;
import travelagency.model.Client;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Dialogs;
import travelagency.ui.support.Formats;
import travelagency.ui.support.Forms;
import travelagency.ui.support.RecordTableModel;
import travelagency.ui.support.Tables;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Вкладка «Клиенты»: поиск, добавление, изменение, удаление. */
public final class ClientPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final UserSession session;
    private final JTextField searchField = new JTextField(20);
    private final RecordTableModel<Client> model = new RecordTableModel<>(List.of(
            new RecordTableModel.Column<>("ФИО", Client::fullName),
            new RecordTableModel.Column<>("Паспорт", Client::passportNumber),
            new RecordTableModel.Column<>("Телефон", Client::phone),
            new RecordTableModel.Column<>("Эл. почта", Client::email),
            new RecordTableModel.Column<>("Добавлен", c -> Formats.dateTime(c.createdAt()))));
    private final JTable table = new JTable(model);

    public ClientPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        Tables.setWidths(table, 230, 110, 140, 200, 130);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Поиск (ФИО, телефон, паспорт):"));
        top.add(searchField);
        JButton find = new JButton("Найти");
        find.addActionListener(e -> refresh());
        top.add(find);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton add = new JButton("Добавить");
        add.addActionListener(e -> openForm(null));
        JButton edit = new JButton("Изменить");
        edit.addActionListener(e -> editSelected());
        JButton delete = new JButton("Удалить");
        delete.addActionListener(e -> deleteSelected());
        bottom.add(add);
        bottom.add(edit);
        bottom.add(delete);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        String text = searchField.getText();
        BackgroundRunner.run(this, () -> context.clientService().search(session, text), model::setRows);
    }

    private Client selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.info(this, "Выберите клиента в таблице");
            return null;
        }
        return model.rowAt(table.convertRowIndexToModel(row));
    }

    private void editSelected() {
        Client client = selected();
        if (client != null) {
            openForm(client);
        }
    }

    private void deleteSelected() {
        Client client = selected();
        if (client == null || !Dialogs.confirm(this, "Удалить клиента «" + client.fullName() + "»?")) {
            return;
        }
        BackgroundRunner.run(this, () -> {
            context.clientService().delete(session, client.id());
            return Boolean.TRUE;
        }, done -> refresh());
    }

    private void openForm(Client existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.fullName(), 22);
        JTextField passport = new JTextField(existing == null ? "" : existing.passportNumber(), 22);
        JTextField phone = new JTextField(existing == null ? "" : existing.phone(), 22);
        JTextField email = new JTextField(existing == null ? "" : existing.email(), 22);
        JPanel form = new Forms.Builder()
                .add("ФИО:", name)
                .add("Паспорт (MP1234567):", passport)
                .add("Телефон:", phone)
                .add("Эл. почта:", email)
                .build();
        boolean ok = Forms.showUntilAccepted(this, existing == null ? "Новый клиент" : "Изменение клиента", form, () -> {
            ClientForm data = new ClientForm(name.getText(), passport.getText(), phone.getText(), email.getText());
            if (existing == null) {
                context.clientService().create(session, data);
            } else {
                context.clientService().update(session, existing.id(), data);
            }
        });
        if (ok) {
            refresh();
        }
    }
}
