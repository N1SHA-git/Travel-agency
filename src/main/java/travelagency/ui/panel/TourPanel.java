package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.NewBookingRequest;
import travelagency.dto.PriceQuote;
import travelagency.dto.SortDirection;
import travelagency.dto.TourForm;
import travelagency.dto.TourSearchCriteria;
import travelagency.dto.TourSortField;
import travelagency.dto.TourView;
import travelagency.dto.HotelForm;
import travelagency.exception.TravelAgencyException;
import travelagency.exception.ValidationException;
import travelagency.model.Client;
import travelagency.model.Country;
import travelagency.model.Hotel;
import travelagency.model.TourStatus;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Dialogs;
import travelagency.ui.support.Forms;
import travelagency.ui.support.Formats;
import travelagency.ui.support.RecordTableModel;
import travelagency.ui.support.Tables;
import travelagency.ui.support.Refreshable;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

/** Вкладка «Туры»: поиск и фильтрация (на стороне SQL), пагинация, оформление путёвки, управление каталогом. */
public final class TourPanel extends JPanel implements Refreshable {

    private static final Country ALL_COUNTRIES = new Country(0, "Все страны", "");

    private final AppContext context;
    private final UserSession session;

    private final JComboBox<Country> countryBox = new JComboBox<>();
    private final JTextField hotelField = new JTextField(10);
    private final JTextField fromField = new JTextField(7);
    private final JTextField toField = new JTextField(7);
    private final JTextField minPriceField = new JTextField(6);
    private final JTextField maxPriceField = new JTextField(6);
    private final JCheckBox availableBox = new JCheckBox("Только со свободными местами");
    private final JComboBox<TourSortField> sortBox = new JComboBox<>(TourSortField.values());
    private final JCheckBox descBox = new JCheckBox("По убыванию");

    private final RecordTableModel<TourView> model = new RecordTableModel<>(List.of(
            new RecordTableModel.Column<>("Страна", TourView::country),
            new RecordTableModel.Column<>("Отель", t -> t.hotel() + " " + "★".repeat(t.stars())),
            new RecordTableModel.Column<>("Город", TourView::city),
            new RecordTableModel.Column<>("Начало", t -> Formats.date(t.startDate())),
            new RecordTableModel.Column<>("Окончание", t -> Formats.date(t.endDate())),
            new RecordTableModel.Column<>("Цена за чел.", t -> Formats.money(t.price())),
            new RecordTableModel.Column<>("Свободно / всего", t -> t.seatsAvailable() + " / " + t.seatsTotal()),
            new RecordTableModel.Column<>("Статус", TourView::status)));
    private final JTable table = new JTable(model);
    private final JLabel pageLabel = new JLabel("Стр. 1 из 1");
    private int page;
    private int totalPages = 1;

    public TourPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        Tables.setWidths(table, 90, 230, 110, 90, 90, 100, 110, 80);
        add(buildFilters(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);
    }

    private JPanel buildFilters() {
        // Две строки, чтобы все элементы помещались в окне и не обрезались
        JPanel firstRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        firstRow.add(new JLabel("Страна:"));
        firstRow.add(countryBox);
        firstRow.add(new JLabel("Отель/город:"));
        firstRow.add(hotelField);
        firstRow.add(new JLabel("Заезд с:"));
        firstRow.add(fromField);
        firstRow.add(new JLabel("по:"));
        firstRow.add(toField);
        firstRow.add(new JLabel("Цена от:"));
        firstRow.add(minPriceField);
        firstRow.add(new JLabel("до:"));
        firstRow.add(maxPriceField);

        JPanel secondRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        secondRow.add(availableBox);
        secondRow.add(new JLabel("Сортировка:"));
        secondRow.add(sortBox);
        secondRow.add(descBox);
        JButton find = new JButton("Найти");
        find.addActionListener(e -> {
            page = 0;
            search();
        });
        JButton reset = new JButton("Сбросить");
        reset.addActionListener(e -> resetFilters());
        secondRow.add(find);
        secondRow.add(reset);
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
        JButton book = new JButton("Оформить путёвку");
        book.addActionListener(e -> bookSelected());
        actions.add(book);
        if (session.isAdmin()) {
            JButton add = new JButton("Добавить тур");
            add.addActionListener(e -> openTourForm(null));
            JButton edit = new JButton("Изменить");
            edit.addActionListener(e -> editSelected());
            JButton delete = new JButton("Удалить");
            delete.addActionListener(e -> deleteSelected());
            JButton catalog = new JButton("Справочники…");
            catalog.addActionListener(e -> openCatalogDialog());
            actions.add(add);
            actions.add(edit);
            actions.add(delete);
            actions.add(catalog);
        }
        bottom.add(actions, BorderLayout.EAST);
        return bottom;
    }

    @Override
    public void refresh() {
        BackgroundRunner.run(this, () -> context.catalogService().listCountries(session), countries -> {
            Country selected = (Country) countryBox.getSelectedItem();
            countryBox.removeAllItems();
            countryBox.addItem(ALL_COUNTRIES);
            countries.forEach(countryBox::addItem);
            if (selected != null) {
                for (int i = 0; i < countryBox.getItemCount(); i++) {
                    if (countryBox.getItemAt(i).id() == selected.id()) {
                        countryBox.setSelectedIndex(i);
                    }
                }
            }
            search();
        });
    }

    private void resetFilters() {
        countryBox.setSelectedIndex(0);
        hotelField.setText("");
        fromField.setText("");
        toField.setText("");
        minPriceField.setText("");
        maxPriceField.setText("");
        availableBox.setSelected(false);
        descBox.setSelected(false);
        sortBox.setSelectedIndex(0);
        page = 0;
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

    private TourSearchCriteria buildCriteria() {
        Country country = (Country) countryBox.getSelectedItem();
        Long countryId = country == null || country.id() == 0 ? null : country.id();
        return new TourSearchCriteria(countryId, hotelField.getText(),
                Formats.parseDate("Заезд с", fromField.getText()), Formats.parseDate("Заезд по", toField.getText()),
                Formats.parseMoney("Цена от", minPriceField.getText()),
                Formats.parseMoney("Цена до", maxPriceField.getText()),
                availableBox.isSelected(), (TourSortField) sortBox.getSelectedItem(),
                descBox.isSelected() ? SortDirection.DESC : SortDirection.ASC,
                page, TourSearchCriteria.DEFAULT_PAGE_SIZE);
    }

    private void search() {
        TourSearchCriteria criteria;
        try {
            criteria = buildCriteria();
        } catch (ValidationException e) {
            Dialogs.showError(this, e);
            return;
        }
        BackgroundRunner.run(this, () -> context.tourService().search(session, criteria), result -> {
            model.setRows(result.items());
            totalPages = result.totalPages();
            pageLabel.setText("Стр. " + (page + 1) + " из " + totalPages + "  (найдено: " + result.total() + ")");
        });
    }

    private TourView selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Dialogs.info(this, "Выберите тур в таблице");
            return null;
        }
        return model.rowAt(table.convertRowIndexToModel(row));
    }

    private void bookSelected() {
        TourView tour = selected();
        if (tour == null) {
            return;
        }
        List<Client> clients = context.clientService().search(session, "");
        if (clients.isEmpty()) {
            Dialogs.info(this, "Сначала добавьте клиента на вкладке «Клиенты»");
            return;
        }
        JComboBox<Client> clientBox = new JComboBox<>(clients.toArray(new Client[0]));
        clientBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                Component c = super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Client client) {
                    setText(client.fullName() + " (" + client.passportNumber() + ")");
                }
                return c;
            }
        });
        JSpinner persons = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
        JLabel quote = new JLabel();
        Runnable updateQuote = () -> {
            try {
                PriceQuote q = context.bookingService().quote(session, tour.id(), (Integer) persons.getValue());
                quote.setText("Итого: " + Formats.money(q.totalPrice()) + "  (скидка " + q.discountPercent() + "%)");
            } catch (TravelAgencyException e) {
                quote.setText(e.getMessage());
            }
        };
        persons.addChangeListener(e -> updateQuote.run());
        updateQuote.run();

        JPanel form = new Forms.Builder()
                .add("Тур:", new JLabel(tour.title()))
                .add("Клиент:", clientBox)
                .add("Туристов:", persons)
                .add("Стоимость:", quote)
                .build();
        boolean ok = Forms.showUntilAccepted(this, "Оформление путёвки", form, () ->
                context.bookingService().create(session,
                        new NewBookingRequest(tour.id(), ((Client) clientBox.getSelectedItem()).id(),
                                (Integer) persons.getValue())));
        if (ok) {
            Dialogs.info(this, "Путёвка и договор оформлены. Статус: «Оформлена» (ожидает оплаты).");
            search();
        }
    }

    private void editSelected() {
        TourView tour = selected();
        if (tour != null) {
            openTourForm(tour);
        }
    }

    private void deleteSelected() {
        TourView tour = selected();
        if (tour == null || !Dialogs.confirm(this, "Удалить тур «" + tour.title() + "»?")) {
            return;
        }
        BackgroundRunner.run(this, () -> {
            context.tourService().delete(session, tour.id());
            return Boolean.TRUE;
        }, done -> search());
    }

    private void openTourForm(TourView existing) {
        List<Hotel> hotels = context.catalogService().listHotels(session, null);
        if (hotels.isEmpty()) {
            Dialogs.info(this, "Сначала добавьте отель в справочнике (кнопка «Справочники…»)");
            return;
        }
        JComboBox<Hotel> hotelBox = new JComboBox<>(hotels.toArray(new Hotel[0]));
        JTextField start = new JTextField(10);
        JTextField end = new JTextField(10);
        JTextField price = new JTextField(10);
        JTextField seats = new JTextField(10);
        JComboBox<TourStatus> status = new JComboBox<>(new TourStatus[]{TourStatus.ACTIVE, TourStatus.CANCELLED});
        if (existing != null) {
            for (int i = 0; i < hotels.size(); i++) {
                if (hotels.get(i).id() == existing.hotelId()) {
                    hotelBox.setSelectedIndex(i);
                }
            }
            start.setText(Formats.date(existing.startDate()));
            end.setText(Formats.date(existing.endDate()));
            price.setText(existing.price().toPlainString());
            seats.setText(String.valueOf(existing.seatsTotal()));
            status.setSelectedItem(existing.status() == TourStatus.CANCELLED ? TourStatus.CANCELLED : TourStatus.ACTIVE);
        }
        Forms.Builder builder = new Forms.Builder()
                .add("Отель:", hotelBox)
                .add("Дата начала (" + Formats.DATE_HINT + "):", start)
                .add("Дата окончания:", end)
                .add("Цена за человека:", price)
                .add("Всего мест:", seats);
        if (existing != null) {
            builder.add("Статус:", status);
        }
        boolean ok = Forms.showUntilAccepted(this, existing == null ? "Новый тур" : "Изменение тура",
                builder.build(), () -> {
                    TourForm form = new TourForm(existing == null ? null : existing.id(),
                            ((Hotel) hotelBox.getSelectedItem()).id(),
                            Formats.parseDate("Дата начала", start.getText()),
                            Formats.parseDate("Дата окончания", end.getText()),
                            Formats.parseMoney("Цена", price.getText()),
                            Formats.parseInt("Всего мест", seats.getText()),
                            (TourStatus) status.getSelectedItem());
                    if (existing == null) {
                        context.tourService().create(session, form);
                    } else {
                        context.tourService().update(session, form);
                    }
                });
        if (ok) {
            search();
        }
    }

    private void openCatalogDialog() {
        Object[] options = {"Добавить страну", "Добавить отель", "Закрыть"};
        int choice = javax.swing.JOptionPane.showOptionDialog(this, "Справочники каталога", "Справочники",
                javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE,
                null, options, options[2]);
        if (choice == 0) {
            JTextField name = new JTextField(16);
            JTextField iso = new JTextField(4);
            JPanel form = new Forms.Builder().add("Название:", name).add("Код (TR, EG…):", iso).build();
            if (Forms.showUntilAccepted(this, "Новая страна", form,
                    () -> context.catalogService().createCountry(session, name.getText(), iso.getText()))) {
                refresh();
            }
        } else if (choice == 1) {
            List<Country> countries = context.catalogService().listCountries(session);
            if (countries.isEmpty()) {
                Dialogs.info(this, "Сначала добавьте страну");
                return;
            }
            JComboBox<Country> countryChoice = new JComboBox<>(countries.toArray(new Country[0]));
            JTextField name = new JTextField(16);
            JTextField city = new JTextField(16);
            JSpinner stars = new JSpinner(new SpinnerNumberModel(4, 1, 5, 1));
            JPanel form = new Forms.Builder().add("Страна:", countryChoice).add("Название:", name)
                    .add("Город:", city).add("Звёзд:", stars).build();
            Forms.showUntilAccepted(this, "Новый отель", form, () ->
                    context.catalogService().createHotel(session, new HotelForm(
                            ((Country) countryChoice.getSelectedItem()).id(), name.getText(), city.getText(),
                            (Integer) stars.getValue())));
        }
    }
}
