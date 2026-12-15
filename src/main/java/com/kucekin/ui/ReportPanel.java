package com.kucekin.ui;

import com.kucekin.dao.ReportDAO;
import com.kucekin.model.OrderStatus;
import com.kucekin.util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ReportPanel extends JPanel {
    private final ReportDAO dao=new ReportDAO();
    private final JTextField startField=new JTextField(LocalDate.now().withDayOfMonth(1).toString(),10);
    private final JTextField endField=new JTextField(LocalDate.now().toString(),10);
    private final JLabel revenueLabel=new JLabel("Rp 0");
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"Status Pesanan","Jumlah"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable table=new JTable(model);
    public ReportPanel(){
        super(new BorderLayout(0,16));setBackground(UIUtils.BACKGROUND);setBorder(new EmptyBorder(24,26,24,26));
        UIUtils.styleInput(startField);
        UIUtils.styleInput(endField);
        JPanel header=new JPanel(new GridLayout(2,1));header.setOpaque(false);header.add(UIUtils.heading("Laporan"));
        JLabel sub=new JLabel("Rekap pendapatan dan jumlah pesanan berdasarkan periode.");sub.setForeground(UIUtils.MUTED);header.add(sub);add(header,BorderLayout.NORTH);
        JPanel content=new JPanel(new BorderLayout(0,14));content.setOpaque(false);
        JPanel filter=UIUtils.whiteCard();filter.setLayout(new FlowLayout(FlowLayout.LEFT,12,4));
        filter.add(new JLabel("Dari (YYYY-MM-DD)"));filter.add(startField);filter.add(new JLabel("Sampai (YYYY-MM-DD)"));filter.add(endField);
        JButton generate=UIUtils.button("Tampilkan Laporan");filter.add(generate);content.add(filter,BorderLayout.NORTH);
        JPanel center=new JPanel(new GridLayout(1,2,14,0));center.setOpaque(false);
        JPanel revenue=UIUtils.whiteCard();revenue.setLayout(new BoxLayout(revenue,BoxLayout.Y_AXIS));JLabel rTitle=new JLabel("Total Pendapatan Dibayar");rTitle.setForeground(UIUtils.MUTED);
        revenueLabel.setFont(new Font("SansSerif",Font.BOLD,28));revenueLabel.setForeground(UIUtils.NAVY);revenue.add(rTitle);revenue.add(Box.createVerticalStrut(18));revenue.add(revenueLabel);
        JPanel statuses=UIUtils.whiteCard();statuses.setLayout(new BorderLayout(0,8));JLabel sTitle=new JLabel("Status Pesanan (Order Dibuat pada Periode)");sTitle.setForeground(UIUtils.NAVY);sTitle.setFont(new Font("SansSerif",Font.BOLD,14));
        statuses.add(sTitle,BorderLayout.NORTH);UIUtils.styleTable(table);statuses.add(new JScrollPane(table),BorderLayout.CENTER);
        center.add(revenue);center.add(statuses);content.add(center,BorderLayout.CENTER);add(content,BorderLayout.CENTER);
        generate.addActionListener(e->generateReport());refreshData();
    }
    public void refreshData(){generateReport();}
    private void generateReport(){
        try{LocalDate start=LocalDate.parse(startField.getText().trim()),end=LocalDate.parse(endField.getText().trim());
            if(end.isBefore(start))throw new IllegalArgumentException("Tanggal akhir tidak boleh lebih awal dari tanggal mulai.");
            UIUtils.runAsync(this,()->{
                BigDecimal revenue=dao.getRevenueByPeriod(start,end);Object[][] counts=new Object[OrderStatus.values().length][2];int i=0;
                for(OrderStatus status:OrderStatus.values()){counts[i][0]=status.getLabel();counts[i][1]=dao.getOrderCountByStatusForPeriod(status,start,end);i++;}
                return new Object[]{revenue,counts};
            },result->{revenueLabel.setText(UIUtils.rupiah((BigDecimal)result[0]));model.setRowCount(0);for(Object[] row:(Object[][])result[1])model.addRow(row);});
        }catch(Exception ex){UIUtils.error(this,ex);}
    }
}
