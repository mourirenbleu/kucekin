package ui;

import model.*;
import service.CatalogService;
import util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class ServicePanel extends JPanel {
    private final User currentUser;
    private final CatalogService catalogService = new CatalogService();
    private List<LaundryService> services = List.of();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Nama Layanan", "Jenis", "Satuan", "Harga", "Biaya Tambahan", "Estimasi"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton addButton = UIUtils.button("+ Tambah Layanan");
    private final JButton editButton = UIUtils.secondaryButton("Edit");
    private final JButton toggleButton = UIUtils.secondaryButton("Nonaktifkan");
    private final JButton archiveButton = UIUtils.secondaryButton("Lihat Layanan Nonaktif");
    private boolean showingInactive;
    private boolean busy;

    public ServicePanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        add(buildHeader(), BorderLayout.NORTH);

        UIUtils.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        add(scroll, BorderLayout.CENTER);

        addButton.addActionListener(e -> showForm(null));
        editButton.addActionListener(e -> {
            LaundryService service = selectedService();
            if (service != null) showForm(service);
        });
        toggleButton.addActionListener(e -> toggleService());
        archiveButton.addActionListener(e -> {
            showingInactive = !showingInactive;
            refreshData();
        });

        refreshData();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(UIUtils.heading("Layanan Laundry"));
        JLabel subtitle = new JLabel("Kelola tarif dan status layanan laundry.");
        subtitle.setForeground(UIUtils.MUTED);
        text.add(subtitle);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(addButton);
        actions.add(editButton);
        actions.add(toggleButton);
        actions.add(archiveButton);
        header.add(text, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void updateControls() {
        boolean canManage = currentUser.canManageServices();
        addButton.setEnabled(canManage && !busy && !showingInactive);
        editButton.setEnabled(canManage && !busy && !showingInactive);
        toggleButton.setEnabled(canManage && !busy);
        archiveButton.setEnabled(!busy);
        archiveButton.setText(showingInactive ? "Kembali ke Layanan Aktif" : "Lihat Layanan Nonaktif");
        toggleButton.setText(showingInactive ? "Aktifkan Kembali" : "Nonaktifkan");
    }

    public void refreshData() {
        if (busy) return;
        busy = true;
        updateControls();
        services = List.of();
        model.setRowCount(0);
        boolean inactive = showingInactive;
        UIUtils.runAsync(this, () -> inactive
                ? catalogService.listInactiveServices() : catalogService.listServices(false), list -> {
            services = list;
            for (LaundryService s : list) {
                model.addRow(new Object[]{s.getServiceId(), s.getServiceName(), s.getServiceType().getLabel(),
                        s.getPricingUnit(), UIUtils.rupiah(s.getUnitPrice()), UIUtils.rupiah(s.getAdditionalFee()),
                        s.getEstimatedDays() + " hari"});
            }
            busy = false;
            updateControls();
        }, this::showError);
    }

    private LaundryService selectedService() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih layanan terlebih dahulu.");
            return null;
        }
        return services.get(table.convertRowIndexToModel(row));
    }

    private void showForm(LaundryService old) {
        if (busy || showingInactive || !currentUser.canManageServices()) return;
        boolean isNew = old == null;
        JTextField name = new JTextField(isNew ? "" : old.getServiceName(), 20);
        JComboBox<ServiceType> type = new JComboBox<>(ServiceType.values());
        JComboBox<PricingUnit> unit = new JComboBox<>(PricingUnit.values());
        JTextField price = new JTextField(isNew ? "7000" : old.getUnitPrice().toPlainString(), 12);
        JTextField fee = new JTextField(isNew ? "0" : old.getAdditionalFee().toPlainString(), 12);
        JSpinner days = new JSpinner(new SpinnerNumberModel(isNew ? 2 : old.getEstimatedDays(), 1, 30, 1));
        if (!isNew) {
            type.setSelectedItem(old.getServiceType());
            unit.setSelectedItem(old.getPricingUnit());
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 7, 6));
        form.add(new JLabel("Nama layanan")); form.add(name);
        form.add(new JLabel("Tipe layanan")); form.add(type);
        form.add(new JLabel("Satuan harga")); form.add(unit);
        form.add(new JLabel("Harga per satuan (Rp)")); form.add(price);
        form.add(new JLabel("Biaya tambahan (Rp)")); form.add(fee);
        form.add(new JLabel("Estimasi (hari)")); form.add(days);

        int answer = JOptionPane.showConfirmDialog(this, form, isNew ? "Tambah Layanan" : "Edit Layanan",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;
        try {
            days.commitEdit();
            ServiceType t = (ServiceType) type.getSelectedItem();
            LaundryService service = t.create(isNew ? 0 : old.getServiceId(), name.getText(),
                    (PricingUnit) unit.getSelectedItem(), new BigDecimal(price.getText().trim()),
                    new BigDecimal(fee.getText().trim()), (int) days.getValue());

            busy = true;
            updateControls();
            UIUtils.runAsync(this, () -> {
                if (isNew) catalogService.createService(currentUser, service);
                else catalogService.updateService(currentUser, service);
                return true;
            }, ok -> finishChange("Data layanan berhasil disimpan."), this::showError);
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void toggleService() {
        if (busy || !currentUser.canManageServices()) return;
        LaundryService service = selectedService();
        if (service == null) return;
        boolean active = showingInactive;
        String action = active ? "aktifkan kembali" : "nonaktifkan";
        int answer = JOptionPane.showConfirmDialog(this,
                "Apakah Anda yakin ingin " + action + " layanan " + service.getServiceName() + "?",
                "Konfirmasi Perubahan Status", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        busy = true;
        updateControls();
        UIUtils.runAsync(this, () -> {
            catalogService.setServiceActive(currentUser, service.getServiceId(), active);
            return true;
        }, ok -> finishChange("Status layanan berhasil diperbarui."), this::showError);
    }

    private void finishChange(String message) {
        busy = false;
        refreshData();
        JOptionPane.showMessageDialog(this, message);
    }

    private void showError(Throwable error) {
        busy = false;
        updateControls();
        UIUtils.error(this, error);
    }
}