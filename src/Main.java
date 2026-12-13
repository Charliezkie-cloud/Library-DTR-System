import Views.MainView;

import javax.swing.*;
import java.io.IOException;

public class Main {
  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
      try {
        new MainView().setVisible(true);
      } catch (IOException ex) {
        JOptionPane.showMessageDialog(
                null,
                "Could not initialize data folder: " + ex.getMessage(),
                "Startup Error",
                JOptionPane.ERROR_MESSAGE
        );
      }
    });
  }
}