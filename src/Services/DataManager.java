package Services;

import Models.DTRRecord;
import Models.MonthlyDTRReport;
import Models.SectionAttendanceReport;
import Models.StaffAccount;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DataManager {
  private final Path dataDirectory = Paths.get("data");
  private final Path accountsFile = dataDirectory.resolve("accounts.csv");
  private final Path attendanceFile = dataDirectory.resolve("attendance.csv");
  private static final int HASH_ITERATIONS = 120_000;
  private static final int HASH_BITS = 256;

  public DataManager() throws IOException {
    Files.createDirectories(dataDirectory);
    if (!Files.exists(accountsFile)) Files.createFile(accountsFile);
    if (!Files.exists(attendanceFile)) Files.createFile(attendanceFile);
  }

  public static String csv(String value) {
    if (value == null) value = "";
    return "\"" + value.replace("\"", "\"\"") + "\"";
  }

  private List<String[]> readCsv(Path file) throws IOException {
    List<String[]> result = new ArrayList<>();
    if (!Files.exists(file)) return result;
    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
      if (!line.isBlank()) result.add(parseCsvLine(line));
    }
    return result;
  }

  private String[] parseCsvLine(String line) {
    List<String> fields = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < line.length(); i++) {
      char ch = line.charAt(i);
      if (ch == '"') {
        if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
          current.append('"');
          i++;
        } else {
          quoted = !quoted;
        }
      } else if (ch == ',' && !quoted) {
        fields.add(current.toString());
        current.setLength(0);
      } else {
        current.append(ch);
      }
    }
    fields.add(current.toString());
    return fields.toArray(new String[0]);
  }

  private String newSalt() {
    byte[] bytes = new byte[16];
    new SecureRandom().nextBytes(bytes);
    return Base64.getEncoder().encodeToString(bytes);
  }

  private String hashPassword(String password, String salt) throws Exception {
    byte[] saltBytes = Base64.getDecoder().decode(salt);
    KeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, HASH_ITERATIONS, HASH_BITS);
    byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    return Base64.getEncoder().encodeToString(hash);
  }

  private boolean passwordMatches(String password, String salt, String expectedHash) {
    try {
      byte[] actual = Base64.getDecoder().decode(hashPassword(password, salt));
      byte[] expected = Base64.getDecoder().decode(expectedHash);
      return MessageDigest.isEqual(actual, expected);
    } catch (Exception ex) {
      return false;
    }
  }

  public boolean usernameExists(String username) throws IOException {
    for (String[] row : readCsv(accountsFile)) {
      if (row.length >= 1 && row[0].equalsIgnoreCase(username.trim())) return true;
    }
    return false;
  }

  public boolean fullNameExists(String fullName) throws IOException {
    for (String[] row : readCsv(accountsFile)) {
      if (row.length >= 4 && row[3].equalsIgnoreCase(fullName.trim())) return true;
    }
    return false;
  }

  public void createAccount(String username, String password, String fullName, String section)
          throws IOException {
    if (username == null || !username.matches("[A-Za-z0-9_.-]{3,24}"))
      throw new IllegalArgumentException("Username must be 3–24 characters and use letters, numbers, dot, dash, or underscore.");
    if (password == null || password.length() < 6)
      throw new IllegalArgumentException("Password must contain at least 6 characters.");
    if (fullName == null || !fullName.trim().matches("[A-Za-z][A-Za-z .'-]{1,79}"))
      throw new IllegalArgumentException("Enter a valid full name.");
    if (section == null || section.isBlank())
      throw new IllegalArgumentException("Choose a library section.");
    if (usernameExists(username)) throw new IllegalArgumentException("Username already exists.");
    if (fullNameExists(fullName)) throw new IllegalArgumentException("This full name already has an account.");

    String salt = newSalt();
    String hash;
    try { hash = hashPassword(password, salt); }
    catch (Exception ex) { throw new IOException("Could not secure the password.", ex); }

    try (BufferedWriter writer = Files.newBufferedWriter(accountsFile, StandardCharsets.UTF_8,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
      writer.write(String.join(",", csv(username.trim()), csv(salt), csv(hash),
              csv(fullName.trim()), csv(section)));
      writer.newLine();
    }
  }

  public StaffAccount authenticate(String username, String password) throws IOException {
    for (String[] row : readCsv(accountsFile)) {
      if (row.length >= 5 && row[0].equals(username.trim())
              && passwordMatches(password, row[1], row[2])) {
        return new StaffAccount(row[0], row[1], row[2], row[3], row[4]);
      }
    }
    return null;
  }

  public void logAttendance(String username, String section) throws IOException {
    try (BufferedWriter writer = Files.newBufferedWriter(attendanceFile, StandardCharsets.UTF_8,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
      writer.write(String.join(",", csv(LocalDate.now().toString()),
              csv(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))),
              csv(username), csv(section)));
      writer.newLine();
    }
  }

  public Set<String> getTodaysUsers(String section) throws IOException {
    Set<String> users = new LinkedHashSet<>();
    String today = LocalDate.now().toString();
    for (String[] row : readCsv(attendanceFile)) {
      if (row.length >= 4 && row[0].equals(today) && row[3].equals(section))
        users.add(row[2]);
    }
    return users;
  }

  private Path dtrFile(String username, String section, int year, int month) {
    String safeUser = username.replaceAll("[^A-Za-z0-9_.-]", "_");
    String safeSection = section.replaceAll("[^A-Za-z0-9_-]", "_");
    return dataDirectory.resolve("dtr_" + safeUser + "_" + safeSection + "_" + year + "_" +
            String.format("%02d", month) + ".csv");
  }

  public List<DTRRecord> loadMonth(String username, String section, int year, int month)
          throws IOException {
    Path file = dtrFile(username, section, year, month);
    List<DTRRecord> records = new ArrayList<>();
    YearMonth ym = YearMonth.of(year, month);
    Map<Integer, DTRRecord> byDay = new HashMap<>();
    for (int day = 1; day <= ym.lengthOfMonth(); day++)
      byDay.put(day, new DTRRecord(ym.atDay(day)));

    for (String[] row : readCsv(file)) {
      if (row.length >= 5) {
        try {
          int day = Integer.parseInt(row[0]);
          DTRRecord record = byDay.get(day);
          if (record != null) record.setTimes(row[1], row[2], row[3], row[4]);
        } catch (RuntimeException ignored) { }
      }
    }
    records.addAll(byDay.values());
    return records;
  }

  public void saveMonth(String username, String section, int year, int month,
                        List<DTRRecord> records) throws IOException {
    Path file = dtrFile(username, section, year, month);
    Path temp = file.resolveSibling(file.getFileName() + ".tmp");
    try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
      writer.write("Day,AM Arrival,AM Departure,PM Arrival,PM Departure");
      writer.newLine();
      for (DTRRecord r : records) {
        writer.write(String.join(",", csv(String.valueOf(r.getDate().getDayOfMonth())),
                csv(r.getAmArrival()), csv(r.getAmDeparture()),
                csv(r.getPmArrival()), csv(r.getPmDeparture())));
        writer.newLine();
      }
    }
    try {
      Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException ex) {
      Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  public MonthlyDTRReport createMonthlyReport(
          String username, String fullName, String section,
          int year, int month, List<DTRRecord> records
  ) {
    List<List<String>> rows = new ArrayList<>();
    int totalMinutes = 0;
    for (DTRRecord r : records) {
      int minutes = r.getTotalMinutes();
      totalMinutes += minutes;
      rows.add(List.of(String.valueOf(r.getDate().getDayOfMonth()),
              r.getAmArrival(), r.getAmDeparture(), r.getPmArrival(), r.getPmDeparture(),
              String.valueOf(minutes / 60), String.valueOf(minutes % 60)));
    }
    String title = "Daily Time Record | " + fullName + " | " + section + " | " +
            YearMonth.of(year, month);
    rows.add(List.of("TOTAL", "", "", "", "", String.valueOf(totalMinutes / 60),
            String.valueOf(totalMinutes % 60)));
    return new MonthlyDTRReport(title,
            List.of("Day", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure", "Hours", "Minutes"),
            rows);
  }

  public SectionAttendanceReport createSectionReport(String section) throws IOException {
    List<List<String>> rows = new ArrayList<>();
    for (String username : getTodaysUsers(section)) {
      String fullName = username;
      for (String[] account : readCsv(accountsFile)) {
        if (account.length >= 5 && account[0].equals(username)) {
          fullName = account[3];
          break;
        }
      }
      rows.add(List.of(LocalDate.now().toString(), username, fullName, section));
    }
    return new SectionAttendanceReport("Today's Section Attendance | " + section,
            List.of("Date", "Username", "Full Name", "Section"), rows);
  }
}
