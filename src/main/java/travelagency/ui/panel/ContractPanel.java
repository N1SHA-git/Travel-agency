package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.ContractView;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Dialogs;
import travelagency.ui.support.Formats;
import travelagency.ui.support.RecordTableModel;
import travelagency.ui.support.Tables;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

/** Вкладка «Договоры»: журнал договоров с клиентами и экспорт выбранного договора. */
public final class ContractPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final UserSession session;
    private final JTextField searchField = new JTextField(20);
    private final RecordTableModel<ContractView> model = new RecordTableModel<>(List.of(
            new RecordTableModel.Column<>("Номер", ContractView::number),
            new RecordTableModel.Column<>("Клиент", ContractView::clientName),
            new RecordTableModel.Column<>("Тур", c -> c.country() + ", " + c.hotel()),
            new RecordTableModel.Column<>("Даты", c -> Formats.date(c.startDate()) + " - " + Formats.date(c.endDate())),
            new RecordTableModel.Column<>("Сумма", c -> Formats.money(c.amount())),
            new RecordTableModel.Column<>("Статус", ContractView::status),
            new RecordTableModel.Column<>("Подписан", c -> Formats.date(c.signedDate())),
            new RecordTableModel.Column<>("Составлен", c -> Formats.dateTime(c.createdAt()))));
    private final JTable table = new JTable(model);

    public ContractPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        Tables.setWidths(table, 110, 190, 220, 170, 90, 90, 90, 120);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Поиск (номер, клиент):"));
        top.add(searchField);
        JButton find = new JButton("Найти");
        find.addActionListener(e -> refresh());
        top.add(find);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton export = new JButton("Экспорт договора в CSV");
        export.addActionListener(e -> exportSelected());
        bottom.add(export);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        String text = searchField.getText();
        BackgroundRunner.run(this, () -> context.contractService().search(session, text), model::setRows);
    }

    private void exportSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.info(this, "Выберите договор в таблице");
            return;
        }
        ContractView contract = model.rowAt(table.convertRowIndexToModel(row));
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(contract.number() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        BackgroundRunner.run(this, () -> {
            context.exportService().exportContract(session, contract.id(), target);
            return target;
        }, saved -> Dialogs.info(this, "Договор сохранён: " + saved));
    }
}
