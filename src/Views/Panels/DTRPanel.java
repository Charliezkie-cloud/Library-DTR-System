package Views.Panels;

import Models.*;
import Services.CsvReportExporter;
import Services.DataManager;
import Views.MainView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DTRPanel extends JPanel {
  private final MainView parent;
  private final DataManager data;
  private StaffAccount account;
  private final JComboBox<String> monthBox = new JComboBox<>();
  private final JSpinner yearSpinner = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2000, 2100, 1));
  private final JTextField nameField = new JTextField(22);
  private final JLabel loggedInLabel = new JLabel("Not logged in");
  private final DefaultTableModel model = new DefaultTableModel(
          new Object[]{"Day", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure", "Hours", "Minutes"}, 0) {
    @Override public boolean isCellEditable(int row, int column) { return column >= 1 && column <= 4; }
  };
  private final JTable table = new JTable(model);
  private final JPanel usersPanel = new JPanel();
  private boolean loading = false;
  private final String[] months = {"January","February","March","April","May","June",
          "July","August","September","October","November","December"};

  public DTRPanel(MainView parent, DataManager data) {
    this.parent = parent;
    this.data = data;
    setLayout(new BorderLayout(10, 10));
    setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
    for (String m : months) monthBox.addItem(m);
    monthBox.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
    buildUI();
    monthBox.addActionListener(e -> { if (account != null && !loading) loadMonth(); });
    yearSpinner.addChangeListener(e -> { if (account != null && !loading) loadMonth(); });
    model.addTableModelListener(e -> {
      if (!loading && account != null && e.getColumn() >= 1 && e.getColumn() <= 4) {
        updateCalculatedRow(e.getFirstRow());
        saveCurrentMonthQuietly();
      }
    });
  }

  private void buildUI() {
    JPanel top = new JPanel(new GridLayout(0, 4, 8, 6));
    nameField.setEditable(false);
    top.add(new JLabel("Name")); top.add(nameField);
    top.add(new JLabel("Month")); top.add(monthBox);
    top.add(new JLabel("Year")); top.add(yearSpinner);
    add(top, BorderLayout.NORTH);

    table.setRowHeight(24);
    table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
    add(new JScrollPane(table), BorderLayout.CENTER);

    JPanel side = new JPanel();
    side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
    side.setPreferredSize(new Dimension(245, 0));
    side.setBorder(BorderFactory.createTitledBorder("Section Dashboard"));
    side.add(loggedInLabel);
    side.add(Box.createVerticalStrut(12));

    JButton quick = new JButton("Quick Timestamp");
    quick.addActionListener(e -> quickTimestamp());
    JButton save = new JButton("Save DTR");
    save.addActionListener(e -> saveCurrentMonth());
    JButton export = new JButton("Export Monthly DTR CSV");
    export.addActionListener(e -> exportMonthly());
    JButton sectionExport = new JButton("Export Today's Section CSV");
    sectionExport.addActionListener(e -> exportSection());
    JButton print = new JButton("Print Monthly DTR");
    print.addActionListener(e -> printMonthly());
    JButton logout = new JButton("Back to Sections / Logout");
    logout.addActionListener(e -> parent.logout());

    for (JButton b : java.util.List.of(quick, save, export, sectionExport, print, logout)) {
      b.setAlignmentX(Component.LEFT_ALIGNMENT);
      b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
      side.add(b);
      side.add(Box.createVerticalStrut(7));
    }
    side.add(new JLabel("Today's users in this section:"));
    usersPanel.setLayout(new BoxLayout(usersPanel, BoxLayout.Y_AXIS));
    side.add(new JScrollPane(usersPanel));
    add(side, BorderLayout.EAST);
  }

  public void loadAccount(StaffAccount account) {
    this.account = account;
    loggedInLabel.setText("<html><b>" + account.getFullName() + "</b><br>" +
            account.getUsername() + "<br>" + account.getSection() + "</html>");
    nameField.setText(account.getFullName());
    loadMonth();
    refreshUsers();
  }

  private int selectedMonth() { return monthBox.getSelectedIndex() + 1; }
  private int selectedYear() { return (Integer) yearSpinner.getValue(); }

  private void loadMonth() {
    if (account == null) return;
    loading = true;
    try {
      java.util.List<DTRRecord> records = data.loadMonth(account.getUsername(), account.getSection(),
              selectedYear(), selectedMonth());
      model.setRowCount(0);
      for (DTRRecord r : records) {
        model.addRow(new Object[]{r.getDate().getDayOfMonth(), r.getAmArrival(),
                r.getAmDeparture(), r.getPmArrival(), r.getPmDeparture(),
                r.getHours(), r.getMinutesRemainder()});
      }
    } catch (IOException ex) {
      showError("Could not load this month's DTR: " + ex.getMessage());
    } finally {
      loading = false;
    }
  }

  private java.util.List<DTRRecord> collectRecords() {
    List<DTRRecord> records = new ArrayList<>();
    YearMonth ym = YearMonth.of(selectedYear(), selectedMonth());
    for (int row = 0; row < model.getRowCount(); row++) {
      DTRRecord record = new DTRRecord(ym.atDay(row + 1));
      record.setTimes(value(row,1), value(row,2), value(row,3), value(row,4));
      records.add(record);
    }
    return records;
  }

  private String value(int row, int col) {
    Object v = model.getValueAt(row, col);
    return v == null ? "" : v.toString().trim();
  }

  private void updateCalculatedRow(int row) {
    if (row < 0 || row >= model.getRowCount()) return;
    try {
      DTRRecord record = new DTRRecord(YearMonth.of(selectedYear(), selectedMonth()).atDay(row + 1));
      record.setTimes(value(row,1), value(row,2), value(row,3), value(row,4));
      loading = true;
      model.setValueAt(record.getHours(), row, 5);
      model.setValueAt(record.getMinutesRemainder(), row, 6);
    } catch (Exception ex) {
      JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Time Entry", JOptionPane.WARNING_MESSAGE);
    } finally {
      loading = false;
    }
  }

  private void saveCurrentMonthQuietly() {
    try { data.saveMonth(account.getUsername(), account.getSection(), selectedYear(), selectedMonth(), collectRecords()); }
    catch (Exception ex) { showError("Auto-save failed: " + ex.getMessage()); }
  }

  public void saveCurrentMonth() {
    if (account == null) return;
    try {
      data.saveMonth(account.getUsername(), account.getSection(), selectedYear(), selectedMonth(), collectRecords());
      JOptionPane.showMessageDialog(this, "DTR saved successfully.");
    } catch (Exception ex) { showError("Could not save DTR: " + ex.getMessage()); }
  }

  private void quickTimestamp() {
    if (account == null) return;
    LocalDate today = LocalDate.now();
    if (today.getMonthValue() != selectedMonth() || today.getYear() != selectedYear()) {
      JOptionPane.showMessageDialog(this, "Select the current month and year before using Quick Timestamp.");
      return;
    }
    int row = today.getDayOfMonth() - 1;
    String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    for (int col = 1; col <= 4; col++) {
      if (value(row, col).isEmpty()) {
        model.setValueAt(now, row, col);
        JOptionPane.showMessageDialog(this, "Timestamp recorded: " + now);
        return;
      }
    }
    JOptionPane.showMessageDialog(this, "All four time fields for today are already filled.");
  }

  private MonthlyDTRReport monthlyReport() {
    return data.createMonthlyReport(account.getUsername(), account.getFullName(), account.getSection(),
            selectedYear(), selectedMonth(), collectRecords());
  }

  private void exportMonthly() {
    if (account == null) return;
    JFileChooser chooser = new JFileChooser();
    chooser.setSelectedFile(new File("DTR_" + account.getUsername() + "_" + selectedYear() +
            "_" + String.format("%02d", selectedMonth()) + ".csv"));
    if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    try {
      new CsvReportExporter().export(monthlyReport(), chooser.getSelectedFile());
      JOptionPane.showMessageDialog(this, "Monthly DTR exported.");
    } catch (IOException ex) { showError("Export failed: " + ex.getMessage()); }
  }

  private void exportSection() {
    if (account == null) return;
    JFileChooser chooser = new JFileChooser();
    chooser.setSelectedFile(new File("Section_Attendance_Today.csv"));
    if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    try {
      DTRReport report = data.createSectionReport(account.getSection());
      new CsvReportExporter().export(report, chooser.getSelectedFile());
      JOptionPane.showMessageDialog(this, "Today's section attendance exported.");
    } catch (IOException ex) { showError("Export failed: " + ex.getMessage()); }
  }

  private void printMonthly() {
    if (account == null) return;
    PrinterJob job = PrinterJob.getPrinterJob();
    job.setJobName("Library Monthly DTR");
    job.setPrintable(new DTRPrintable(monthlyReport()));
    if (job.printDialog()) {
      try { job.print(); }
      catch (PrinterException ex) { showError("Printing failed: " + ex.getMessage()); }
    }
  }

  private void refreshUsers() {
    usersPanel.removeAll();
    try {
      Set<String> users = data.getTodaysUsers(account.getSection());
      if (users.isEmpty()) usersPanel.add(new JLabel("No login recorded today."));
      for (String username : users) usersPanel.add(new JLabel("• " + username));
    } catch (IOException ex) {
      usersPanel.add(new JLabel("Could not load today's users."));
    }
    usersPanel.revalidate();
    usersPanel.repaint();
  }

  public void clearSession() {
    account = null;
    loggedInLabel.setText("Not logged in");
    nameField.setText("");
    model.setRowCount(0);
    usersPanel.removeAll();
    usersPanel.revalidate();
    usersPanel.repaint();
  }

  private void showError(String message) {
    JOptionPane.showMessageDialog(this, message, "System Error", JOptionPane.ERROR_MESSAGE);
  }
}

