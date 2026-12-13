package Services;

import Models.DTRReport;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public class CsvReportExporter {
  public void export(DTRReport report, File destination) throws IOException {
    try (BufferedWriter writer = Files.newBufferedWriter(destination.toPath(), StandardCharsets.UTF_8)) {
      writer.write(DataManager.csv(report.getReportType() + " | " + report.getTitle()));
      writer.newLine();
      writer.write(String.join(",", report.getHeaders().stream().map(DataManager::csv).toList()));
      writer.newLine();
      for (List<String> row : report.getRows()) {
        writer.write(String.join(",", row.stream().map(DataManager::csv).toList()));
        writer.newLine();
      }
    }
  }
}
