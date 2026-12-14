package travelagency.ui.panel;

import travelagency.AppContext;
import travelagency.dto.ReportTable;
import travelagency.dto.ReportType;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;
import travelagency.ui.support.Dialogs;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Path;

/** Вкладка «Отчёты» (администратор): агрегирующие SQL-запросы и экспорт результата в CSV. */
public final class ReportPanel extends JPanel {

    private final AppContext context;
    private final UserSession session;
    private final JComboBox<ReportType> typeBox = new JComboBox<>(ReportType.values());
    private final JSpinner minBookings = new JSpinner(new SpinnerNumberModel(1, 0, 1000, 1));
    private final JTable table = new JTable();
    private ReportTable current;

    public ReportPanel(AppContext context, UserSession session) {
        this.context = context;
        this.session = session;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setRowHeight(24);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Отчёт:"));
        top.add(typeBox);
        top.add(new JLabel("Минимум путёвок в строке:"));
        top.add(minBookings);
        JButton build = new JButton("Построить");
        build.addActionListener(e -> build());
        top.add(build);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton export = new JButton("Экспорт в CSV");
        export.addActionListener(e -> export());
        bottom.add(export);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private void build() {
        ReportType type = (ReportType) typeBox.getSelectedItem();
        int min = (Integer) minBookings.getValue();
        BackgroundRunner.run(this, () -> context.analyticsService().build(session, type, min), report -> {
            current = report;
            DefaultTableModel model = new DefaultTableModel(report.columns().toArray(), 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            report.rows().forEach(row -> model.addRow(row.toArray()));
            table.setModel(model);
        });
    }

    private void export() {
        if (current == null) {
            Dialogs.info(this, "Сначала постройте отчёт");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("report.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        ReportTable report = current;
        BackgroundRunner.run(this, () -> {
            context.exportService().exportReport(session, report, target);
            return target;
        }, saved -> Dialogs.info(this, "Отчёт сохранён: " + saved));
    }
}
