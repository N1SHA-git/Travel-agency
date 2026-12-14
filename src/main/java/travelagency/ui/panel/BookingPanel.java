package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.BookingSearchCriteria;
import travelagency.dto.BookingSortField;
import travelagency.dto.BookingView;
import travelagency.dto.SortDirection;
import travelagency.exception.ValidationException;
import travelagency.model.BookingStatus;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Dialogs;
import travelagency.ui.support.Formats;
import travelagency.ui.support.RecordTableModel;
import travelagency.ui.support.Tables;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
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

/** Вкладка «Журнал путёвок»: фильтры, пагинация, оплата, отмена, экспорт в CSV. */
public final class BookingPanel extends JPanel implements Refreshable {

    private static final String ALL_STATUSES = "Все статусы";

    private final AppContext context;
    private final UserSession session;
    private final JTextField textField = new JTextField(14);
    private final JComboBox<Object> statusBox = new JComboBox<>();
    private final JTextField fromField = new JTextField(7);
    private final JTextField toField = new JTextField(7);
    private final JComboBox<BookingSortField> sortBox = new JComboBox<>(BookingSortField.values());
    private final JCheckBox ascBox = new JCheckBox("По возрастанию");

    private final RecordTableModel<BookingView> model = new RecordTableModel<>(List.of(
            new RecordTableModel.Column<>("№", BookingView::id),
            new RecordTableModel.Column<>("Договор", BookingView::contractNumber),
            new RecordTableModel.Column<>("Клиент", BookingView::clientName),
            new RecordTableModel.Column<>("Тур", b -> b.country() + ", " + b.hotel()),
            new RecordTableModel.Column<>("Даты", b -> Formats.date(b.startDate()) + " - " + Formats.date(b.endDate())),
            new RecordTableModel.Column<>("Чел.", BookingView::personsCount),
            new RecordTableModel.Column<>("Скидка, %", b -> b.discountPercent().stripTrailingZeros().toPlainString()),
            new RecordTableModel.Column<>("Сумма", b -> Formats.money(b.totalPrice())),
            new RecordTableModel.Column<>("Статус", BookingView::status),
            new RecordTableModel.Column<>("Менеджер", BookingView::managerName),
            new RecordTableModel.Column<>("Оформлена", b -> Formats.dateTime(b.createdAt()))));
    private final JTable table = new JTable(model);
    private final JLabel pageLabel = new JLabel("Стр. 1 из 1");
    private int page;
    private int totalPages = 1;

    public BookingPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        Tables.setWidths(table, 40, 130, 210, 190, 170, 45, 70, 90, 90, 110, 120);

        statusBox.addItem(ALL_STATUSES);
        for (BookingStatus s : BookingStatus.values()) {
            statusBox.addItem(s);
        }
        add(buildFilters(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);
    }

    private JPanel buildFilters() {
        JPanel firstRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        firstRow.add(new JLabel("Клиент/договор:"));
        firstRow.add(textField);
        firstRow.add(new JLabel("Статус:"));
        firstRow.add(statusBox);
        firstRow.add(new JLabel("Оформлена с:"));
        firstRow.add(fromField);
        firstRow.add(new JLabel("по:"));
        firstRow.add(toField);

        JPanel secondRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        secondRow.add(new JLabel("Сортировка:"));
        secondRow.add(sortBox);
        secondRow.add(ascBox);
        JButton find = new JButton("Найти");
        find.addActionListener(e -> {
            page = 0;
            search();
        });
        secondRow.add(find);
        fromField.setToolTipText(Formats.DATE_HINT);
        toField.setToolTipText(Formats.DATE_HINT);

        JPanel filters = new JPanel();
        filters.setLayout(new javax.swing.BoxLayout(filters, javax.swing.BoxLayout.Y_AXIS));
        filters.add(firstRow);
        filters.add(secondRow);
        return filters;
    }

    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new BorderLayout());
        JPanel paging = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton prev = new JButton("◀");
        JButton next = new JButton("▶");
        prev.addActionListener(e -> changePage(-1));
        next.addActionListener(e -> changePage(1));
        paging.add(prev);
        paging.add(pageLabel);
        paging.add(next);
        bottom.add(paging, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton pay = new JButton("Оплатить");
        pay.addActionListener(e -> paySelected());
        JButton cancel = new JButton("Отменить путёвку");
        cancel.addActionListener(e -> cancelSelected());
        JButton exportContract = new JButton("Договор в CSV");
        exportContract.addActionListener(e -> exportContract());
        JButton exportJournal = new JButton("Журнал в CSV");
        exportJournal.addActionListener(e -> exportJournal());
        actions.add(pay);
        actions.add(cancel);
        actions.add(exportContract);
        actions.add(exportJournal);
        bottom.add(actions, BorderLayout.EAST);
        return bottom;
    }

    @Override
    public void refresh() {
        search();
    }

    private void changePage(int delta) {
        int target = page + delta;
        if (target < 0 || target >= totalPages) {
            return;
        }
        page = target;
        search();
    }

    private BookingSearchCriteria buildCriteria() {
        Object status = statusBox.getSelectedItem();
        return new BookingSearchCriteria(textField.getText(),
                status instanceof BookingStatus s ? s : null,
                Formats.parseDate("Оформлена с", fromField.getText()),
                Formats.parseDate("Оформлена по", toField.getText()),
                (BookingSortField) sortBox.getSelectedItem(),
                ascBox.isSelected() ? SortDirection.ASC : SortDirection.DESC,
                page, BookingSearchCriteria.DEFAULT_PAGE_SIZE);
    }

    private void search() {
        BookingSearchCriteria criteria;
        try {
            criteria = buildCriteria();
        } catch (ValidationException e) {
            Dialogs.showError(this, e);
            return;
        }
        BackgroundRunner.run(this, () -> context.bookingService().search(session, criteria), result -> {
            model.setRows(result.items());
            totalPages = result.totalPages();
            pageLabel.setText("Стр. " + (page + 1) + " из " + totalPages + "  (найдено: " + result.total() + ")");
        });
    }

    private BookingView selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.info(this, "Выберите путёвку в таблице");
            return null;
        }
        return model.rowAt(table.convertRowIndexToModel(row));
    }

    private void paySelected() {
        BookingView b = selected();
        if (b == null || !Dialogs.confirm(this, "Зафиксировать оплату путёвки №" + b.id() + " на сумму "
                + Formats.money(b.totalPrice()) + "?")) {
            return;
        }
        BackgroundRunner.run(this, () -> context.bookingService().pay(session, b.id()), done -> search());
    }

    private void cancelSelected() {
        BookingView b = selected();
        if (b == null || !Dialogs.confirm(this, "Отменить путёвку №" + b.id() + "? Места вернутся в тур, договор будет расторгнут.")) {
            return;
        }
        BackgroundRunner.run(this, () -> context.bookingService().cancel(session, b.id()), done -> search());
    }

    private void exportContract() {
        BookingView b = selected();
        if (b == null) {
            return;
        }
        Path target = chooseFile(b.contractNumber() + ".csv");
        if (target != null) {
            BackgroundRunner.run(this, () -> {
                context.exportService().exportContract(session, b.contractId(), target);
                return target;
            }, saved -> Dialogs.info(this, "Договор сохранён: " + saved));
        }
    }

    private void exportJournal() {
        BookingSearchCriteria criteria;
        try {
            criteria = buildCriteria();
        } catch (ValidationException e) {
            Dialogs.showError(this, e);
            return;
        }
        Path target = chooseFile("journal.csv");
        if (target != null) {
            BackgroundRunner.run(this, () -> {
                context.exportService().exportBookings(session, criteria, target);
                return target;
            }, saved -> Dialogs.info(this, "Журнал сохранён: " + saved));
        }
    }

    private Path chooseFile(String suggestedName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(suggestedName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return chooser.getSelectedFile().toPath();
    }
}
