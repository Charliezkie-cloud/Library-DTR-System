package Models;

import java.util.List;

public class SectionAttendanceReport extends DTRReport {
  public SectionAttendanceReport(String title, List<String> headers, List<List<String>> rows) {
    super(title, headers, rows);
  }
  @Override public String getReportType() { return "Section Attendance"; }
}
