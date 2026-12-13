package Views;

import Models.StaffAccount;
import Services.DataManager;
import Views.Panels.DTRPanel;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

public class MainView extends JFrame {
  public static final String[] SECTIONS = {
          "Periodical Section", "Office Section", "Cataloging Section",
          "Technical Section", "Circulation Section",
          "Information Technology Service Section", "Reserve Section"
  };

  private final CardLayout cards = new CardLayout();
  private final JPanel cardPanel = new JPanel(cards);
  private final DataManager data;
  private final DTRPanel dtrPanel;

  public MainView() throws IOException {
    super("Library Daily Time Record Management System");
    data = new DataManager();
    dtrPanel = new DTRPanel(this, data);
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    setSize(1120, 720);
    setMinimumSize(new Dimension(950, 620));
    setLocationRelativeTo(null);
    cardPanel.add(createWelcomePanel(), "welcome");
    cardPanel.add(createSectionsPanel(), "sections");
    cardPanel.add(dtrPanel, "dashboard");
    setContentPane(cardPanel);
    cards.show(cardPanel, "welcome");
  }

  private JPanel createWelcomePanel() {
    JPanel panel = new JPanel(new GridBagLayout());
    panel.setBackground(new Color(235, 243, 250));
    GridBagConstraints c = new GridBagConstraints();
    c.insets = new Insets(12, 12, 12, 12);
    JLabel title = new JLabel("<html><div style='text-align:center'><h1>LIBRARY DTR</h1>" +
            "<p>Daily Time Record Management System</p></div></html>", SwingConstants.CENTER);
    c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
    panel.add(title, c);
    JButton create = new JButton("Create Staff Account");
    create.addActionListener(e -> showRegistrationDialog());
    JButton login = new JButton("Login to Library Section");
    login.addActionListener(e -> cards.show(cardPanel, "sections"));
    c.gridy = 1; c.gridwidth = 1;
    panel.add(create, c);
    c.gridx = 1;
    panel.add(login, c);
    JLabel note = new JLabel("Records are stored locally on this computer.");
    c.gridx = 0; c.gridy = 2; c.gridwidth = 2;
    panel.add(note, c);
    return panel;
  }

  private JPanel createSectionsPanel() {
    JPanel panel = new JPanel(new BorderLayout(10,10));
    panel.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
    panel.add(new JLabel("Choose your assigned library section to log in:"), BorderLayout.NORTH);
    JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
    for (String section : SECTIONS) {
      JButton button = new JButton(section);
      button.setPreferredSize(new Dimension(260, 75));
      button.addActionListener(e -> showLoginDialog(section));
      grid.add(button);
    }
    panel.add(grid, BorderLayout.CENTER);
    JButton back = new JButton("Back");
    back.addActionListener(e -> cards.show(cardPanel, "welcome"));
    JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
    south.add(back);
    panel.add(south, BorderLayout.SOUTH);
    return panel;
  }

  private void showRegistrationDialog() {
    JTextField username = new JTextField(18);
    JPasswordField password = new JPasswordField(18);
    JTextField fullName = new JTextField(18);
    JComboBox<String> section = new JComboBox<>(SECTIONS);
    JPanel form = new JPanel(new GridLayout(0,2,8,8));
    form.add(new JLabel("Username")); form.add(username);
    form.add(new JLabel("Password")); form.add(password);
    form.add(new JLabel("Full name")); form.add(fullName);
    form.add(new JLabel("Assigned section")); form.add(section);
    int result = JOptionPane.showConfirmDialog(this, form, "Create Staff Account",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
    if (result != JOptionPane.OK_OPTION) return;
    try {
      data.createAccount(username.getText(), new String(password.getPassword()),
              fullName.getText(), (String)section.getSelectedItem());
      JOptionPane.showMessageDialog(this, "Account created successfully. You may now log in.");
    } catch (Exception ex) {
      JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration Error", JOptionPane.WARNING_MESSAGE);
    }
  }

  private void showLoginDialog(String selectedSection) {
    JTextField username = new JTextField(18);
    JPasswordField password = new JPasswordField(18);
    JPanel form = new JPanel(new GridLayout(0,2,8,8));
    form.add(new JLabel("Username")); form.add(username);
    form.add(new JLabel("Password")); form.add(password);
    int result = JOptionPane.showConfirmDialog(this, form, "Login - " + selectedSection,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
    if (result != JOptionPane.OK_OPTION) return;
    try {
      StaffAccount account = data.authenticate(username.getText(), new String(password.getPassword()));
      if (account == null) {
        JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
        return;
      }
      if (!account.getSection().equals(selectedSection)) {
        JOptionPane.showMessageDialog(this, "Access denied. This account is assigned to: " +
                account.getSection(), "Wrong Section", JOptionPane.WARNING_MESSAGE);
        return;
      }
      data.logAttendance(account.getUsername(), account.getSection());
      dtrPanel.loadAccount(account);
      cards.show(cardPanel, "dashboard");
    } catch (IOException ex) {
      JOptionPane.showMessageDialog(this, "Login failed: " + ex.getMessage(), "System Error", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void logout() {
    dtrPanel.clearSession();
    cards.show(cardPanel, "sections");
  }
}
