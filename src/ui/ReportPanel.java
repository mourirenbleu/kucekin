package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseWheelListener;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.text.ParseException;
import java.util.Calendar;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import dao.ReportDAO;
import exception.PermissionDeniedException;
import model.OrderStatus;
import model.User;
import service.InputValidator;
import util.UIUtils;

public class ReportPanel extends JPanel {
    private final User currentUser;
    private final ReportDAO dao=new ReportDAO();
    private final JSpinner startField=dateSpinner(LocalDate.now().withDayOfMonth(1));
    private final JSpinner endField=dateSpinner(LocalDate.now());
    private final JLabel revenueLabel=new JLabel("-");
    private final JLabel periodLabel = new JLabel("Pilih periode laporan.");
    private final JButton generateButton = UIUtils.button("Tampilkan Laporan");
    private boolean loading;

    private record ReportData(BigDecimal revenue, Object[][] counts) {}
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"Status Pesanan","Jumlah"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable table=new JTable(model);
    private static JSpinner dateSpinner(LocalDate initial){
        Date d=Date.from(initial.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner spinner=new JSpinner(new SpinnerDateModel(d,null,null,Calendar.DAY_OF_MONTH));
        JSpinner.DateEditor editor=new JSpinner.DateEditor(spinner,"yyyy-MM-dd");
        spinner.setEditor(editor);
        editor.getFormat().setLenient(false);
        editor.getTextField().setFocusLostBehavior(JFormattedTextField.PERSIST);
        spinner.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        JTextField tf=editor.getTextField();
        tf.setFont(new Font("SansSerif",Font.PLAIN,13));
        tf.setForeground(UIUtils.TEXT);
        tf.setBackground(UIUtils.INPUT_SURFACE);
        tf.setBorder(new EmptyBorder(4,8,4,8));
        spinner.setPreferredSize(new Dimension(150,38));
        MouseWheelListener wheel=e->{
            Object v=e.getWheelRotation()<0?spinner.getNextValue():spinner.getPreviousValue();
            if(v!=null)spinner.setValue(v);
        };
        spinner.addMouseWheelListener(wheel);
        tf.addMouseWheelListener(wheel);
        return spinner;
    }
    private static LocalDate toLocalDate(JSpinner spinner){
        return ((Date)spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
    public ReportPanel(User currentUser){
        super(new BorderLayout(0,16));
        this.currentUser=currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24,26,24,26));

        JPanel header=new JPanel(new GridLayout(2,1));
        header.setOpaque(false);
        header.add(UIUtils.heading("Laporan"));

        JLabel sub=new JLabel("Rekap pendapatan dan jumlah pesanan berdasarkan periode.");
        sub.setForeground(UIUtils.MUTED);
        header.add(sub);
        add(header,BorderLayout.NORTH);

        JPanel content=new JPanel(new BorderLayout(0,14));
        content.setOpaque(false);
        
        JPanel filter=UIUtils.whiteCard();
        filter.setLayout(new FlowLayout(FlowLayout.LEFT,12,4));
        filter.add(new JLabel("Dari "));
        filter.add(startField);
        filter.add(new JLabel("Sampai "));
        filter.add(endField);

        filter.add(generateButton);
        periodLabel.setForeground(UIUtils.MUTED);
        filter.add(periodLabel);
        content.add(filter,BorderLayout.NORTH);

        JPanel center=new JPanel(new GridLayout(1,2,14,0));
        center.setOpaque(false);

        JPanel revenue=UIUtils.whiteCard();
        revenue.setLayout(new BoxLayout(revenue,BoxLayout.Y_AXIS));

        JLabel rTitle=new JLabel("Total Pendapatan Dibayar");
        rTitle.setForeground(UIUtils.MUTED);
        revenueLabel.setFont(new Font("SansSerif",Font.BOLD,28));
        revenueLabel.setForeground(UIUtils.NAVY);
        revenue.add(rTitle);
        revenue.add(Box.createVerticalStrut(18));
        revenue.add(revenueLabel);

        JPanel statuses=UIUtils.whiteCard();
        statuses.setLayout(new BorderLayout(0,8));

        JLabel sTitle=new JLabel("Status Pesanan (Order Dibuat pada Periode)");
        sTitle.setForeground(UIUtils.NAVY);
        sTitle.setFont(new Font("SansSerif",Font.BOLD,14));
        statuses.add(sTitle,BorderLayout.NORTH);
        
        UIUtils.styleTable(table);
        statuses.add(new JScrollPane(table),BorderLayout.CENTER);
        center.add(revenue);
        center.add(statuses);
        content.add(center,BorderLayout.CENTER);
        add(content,BorderLayout.CENTER);
        generateButton.addActionListener(e -> generateReport());
        refreshData();
    }
    
    public void refreshData() {
        generateReport();
    }

    private void setLoading(boolean value) {
        loading = value;
        generateButton.setEnabled(!value);
        generateButton.setText(value ? "Memuat Laporan..." : "Tampilkan Laporan");
        startField.setEnabled(!value);
        endField.setEnabled(!value);
    }

    private void generateReport() {
        if (loading) return;
        try {
            if (!currentUser.canViewReports()) {
                throw new PermissionDeniedException("Anda tidak memiliki izin melihat laporan.");
            }

            startField.commitEdit();
            endField.commitEdit();
            InputValidator.ReportPeriod period = InputValidator.parseReportPeriod(
                    toLocalDate(startField).toString(), toLocalDate(endField).toString());
            LocalDate start = period.start();
            LocalDate end = period.end();
            setLoading(true);
            periodLabel.setText("Memuat data periode...");
            revenueLabel.setText("-");
            model.setRowCount(0);

            UIUtils.runAsync(this, () -> loadReport(start, end), result -> {
                revenueLabel.setText(UIUtils.rupiah(result.revenue()));
                for (Object[] row : result.counts()) model.addRow(row);
                periodLabel.setText("Periode: " + start + " s.d. " + end);
                setLoading(false);
            }, error -> {
                periodLabel.setText("Gagal memuat laporan.");
                setLoading(false);
                UIUtils.error(this, error);
            });
        } catch (ParseException ex) {
            UIUtils.error(this, new IllegalArgumentException("Format tanggal harus YYYY-MM-DD dan tanggal harus valid."));
        } catch (Exception ex) {
            UIUtils.error(this, ex);
        }
    }

    private ReportData loadReport(LocalDate start, LocalDate end) throws java.sql.SQLException {
        BigDecimal revenue = dao.getRevenueByPeriod(start, end);
        OrderStatus[] statuses = OrderStatus.values();
        Object[][] counts = new Object[statuses.length][2];
        for (int i = 0; i < statuses.length; i++) {
            counts[i][0] = statuses[i].getLabel();
            counts[i][1] = dao.getOrderCountByStatusForPeriod(statuses[i], start, end);
        }
        return new ReportData(revenue, counts);
    }
}