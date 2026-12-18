package com.kucekin.ui;

import com.kucekin.model.*;
import com.kucekin.service.CatalogService;
import com.kucekin.service.InputValidator;
import com.kucekin.util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ServicePanel extends JPanel {
    private final User currentUser;
    private final CatalogService catalogService = new CatalogService();
    private List<LaundryService> services = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Nama Layanan", "Jenis", "Satuan", "Harga", "Biaya Tambahan", "Estimasi"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);
    public ServicePanel(User currentUser) {
        super(new BorderLayout(0,16));
        this.currentUser = currentUser; setBackground(UIUtils.BACKGROUND); setBorder(new EmptyBorder(24,26,24,26));
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2,1)); text.setOpaque(false); text.add(UIUtils.heading("Layanan Laundry"));
        JLabel sub = new JLabel("Atur jenis layanan, satuan, harga, dan estimasi pengerjaan."); sub.setForeground(UIUtils.MUTED); text.add(sub); header.add(text, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false);
        JButton add = UIUtils.button("+ Tambah Layanan"), edit = UIUtils.secondaryButton("Edit"), toggle = UIUtils.secondaryButton("Aktif/Nonaktif");
        actions.add(add); actions.add(edit); actions.add(toggle); header.add(actions, BorderLayout.EAST); add(header, BorderLayout.NORTH);
        UIUtils.styleTable(table); add(new JScrollPane(table), BorderLayout.CENTER);
        add.addActionListener(e -> showForm(null)); edit.addActionListener(e -> showForm(selectedService())); toggle.addActionListener(e -> toggleService());
        refreshData();
    }
    public void refreshData() {
        UIUtils.runAsync(this, () -> catalogService.listServices(true), list -> {
            services = list; model.setRowCount(0);
            for (LaundryService s : list) model.addRow(new Object[]{s.getServiceId(), s.getServiceName(), s.getServiceType().getLabel(), s.getPricingUnit(),
                    UIUtils.rupiah(s.getUnitPrice()), UIUtils.rupiah(s.getAdditionalFee()), s.getEstimatedDays()+" hari"+(s.isActive()?"":" (Nonaktif)")});
        });
    }
    private LaundryService selectedService() {
        int row = table.getSelectedRow(); if (row < 0) { JOptionPane.showMessageDialog(this, "Pilih layanan terlebih dahulu."); return null; }
        int id = (int) model.getValueAt(table.convertRowIndexToModel(row),0);
        return services.stream().filter(s -> s.getServiceId()==id).findFirst().orElse(null);
    }
    private void showForm(LaundryService old) {
        JTextField name = new JTextField(old == null ? "" : old.getServiceName(), 20);
        JComboBox<ServiceType> type = new JComboBox<>(ServiceType.values());
        JComboBox<PricingUnit> unit = new JComboBox<>(PricingUnit.values());
        JTextField price = new JTextField(old == null ? "7000" : old.getUnitPrice().toPlainString(), 12);
        JTextField fee = new JTextField(old == null ? "0" : old.getAdditionalFee().toPlainString(), 12);
        JSpinner days = new JSpinner(new SpinnerNumberModel(old == null ? 2 : old.getEstimatedDays(), 1, 30, 1));
        if (old != null) { type.setSelectedItem(old.getServiceType()); unit.setSelectedItem(old.getPricingUnit()); }
        JPanel p = new JPanel(new GridLayout(0,2,7,6));
        p.add(new JLabel("Nama layanan")); p.add(name); p.add(new JLabel("Tipe layanan")); p.add(type);
        p.add(new JLabel("Satuan harga")); p.add(unit); p.add(new JLabel("Harga per satuan (Rp)")); p.add(price);
        p.add(new JLabel("Biaya tambahan (Rp)")); p.add(fee); p.add(new JLabel("Estimasi (hari)")); p.add(days);
        int result = JOptionPane.showConfirmDialog(this,p,old==null?"Tambah Layanan":"Edit Layanan",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        if(result!=JOptionPane.OK_OPTION)return;
        try {
            BigDecimal pprice=new BigDecimal(price.getText().trim()), pfee=new BigDecimal(fee.getText().trim());
            int id=old==null?0:old.getServiceId();
            ServiceType t=(ServiceType)type.getSelectedItem(); PricingUnit u=(PricingUnit)unit.getSelectedItem();
            LaundryService service = t.create(id,name.getText(),u,pprice,pfee,(int)days.getValue());
            InputValidator.validateService(service);
            UIUtils.runAsync(this,()->{if(old==null)catalogService.createService(currentUser,service);else catalogService.updateService(currentUser,service);return true;},ok->refreshData());
        } catch(Exception ex){UIUtils.error(this,ex);}
    }
    private void toggleService(){
        LaundryService s=selectedService(); if(s==null)return;
        UIUtils.runAsync(this,()->{catalogService.setServiceActive(currentUser,s.getServiceId(),!s.isActive());return true;},ok->refreshData());
    }
}
