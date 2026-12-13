package Models;

import java.util.List;

public class MonthlyDTRReport extends DTRReport {
  public MonthlyDTRReport(String title, List<String> headers, List<List<String>> rows) {
    super(title, headers, rows);
  }
  @Override public String getReportType() { return "Monthly DTR"; }
}

