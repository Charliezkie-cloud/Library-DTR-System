package Models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class DTRReport {
  private final String title;
  private final List<String> headers;
  private final List<List<String>> rows;

  protected DTRReport(String title, List<String> headers, List<List<String>> rows) {
    this.title = title;
    this.headers = Collections.unmodifiableList(new ArrayList<>(headers));
    List<List<String>> copy = new ArrayList<>();
    for (List<String> row : rows) copy.add(Collections.unmodifiableList(new ArrayList<>(row)));
    this.rows = Collections.unmodifiableList(copy);
  }

  public String getTitle() { return title; }
  public List<String> getHeaders() { return headers; }
  public List<List<String>> getRows() { return rows; }
  public abstract String getReportType();
}
