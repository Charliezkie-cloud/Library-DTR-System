package Models;

import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.util.List;

public class DTRPrintable implements Printable {
  private final DTRReport report;

  public DTRPrintable(DTRReport report) { this.report = report; }

  @Override
  public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
    List<List<String>> rows = report.getRows();
    int rowsPerPage = 35;
    int start = pageIndex * rowsPerPage;
    if (start >= rows.size()) return NO_SUCH_PAGE;

    Graphics2D g = (Graphics2D) graphics.create();
    g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
    g.setFont(new Font("SansSerif", Font.BOLD, 13));
    g.drawString(report.getTitle(), 10, 20);
    g.setFont(new Font("SansSerif", Font.PLAIN, 9));

    int y = 42;
    String header = String.join(" | ", report.getHeaders());
    g.drawString(header, 10, y);
    y += 18;
    g.drawLine(10, y - 12, (int) pageFormat.getImageableWidth() - 10, y - 12);

    for (int i = start; i < Math.min(start + rowsPerPage, rows.size()); i++) {
      String line = String.join(" | ", rows.get(i));
      if (line.length() > 130) line = line.substring(0, 127) + "...";
      g.drawString(line, 10, y);
      y += 16;
    }
    g.drawString("Page " + (pageIndex + 1), 10, (int) pageFormat.getImageableHeight() - 10);
    g.dispose();
    return PAGE_EXISTS;
  }
}
