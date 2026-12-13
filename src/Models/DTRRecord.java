package Models;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class DTRRecord {
  private final LocalDate date;
  private String amArrival = "";
  private String amDeparture = "";
  private String pmArrival = "";
  private String pmDeparture = "";

  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

  public DTRRecord(LocalDate date) {
    this.date = Objects.requireNonNull(date);
  }

  public LocalDate getDate() { return date; }
  public String getAmArrival() { return amArrival; }
  public String getAmDeparture() { return amDeparture; }
  public String getPmArrival() { return pmArrival; }
  public String getPmDeparture() { return pmDeparture; }

  public void setAmArrival(String value) { amArrival = validateTime(value); }
  public void setAmDeparture(String value) { amDeparture = validateTime(value); }
  public void setPmArrival(String value) { pmArrival = validateTime(value); }
  public void setPmDeparture(String value) { pmDeparture = validateTime(value); }

  private String validateTime(String value) {
    if (value == null || value.trim().isEmpty()) return "";
    String normalized = value.trim();
    try {
      LocalTime.parse(normalized, TIME_FORMAT);
      return normalized;
    } catch (Exception ex) {
      throw new IllegalArgumentException("Enter time using 24-hour HH:mm format.");
    }
  }

  private int duration(String start, String end) {
    if (start.isEmpty() || end.isEmpty()) return 0;
    LocalTime first = LocalTime.parse(start, TIME_FORMAT);
    LocalTime last = LocalTime.parse(end, TIME_FORMAT);
    long minutes = Duration.between(first, last).toMinutes();
    if (minutes < 0) throw new IllegalArgumentException("Departure must not be earlier than arrival.");
    return Math.toIntExact(minutes);
  }

  public int getTotalMinutes() {
    return duration(amArrival, amDeparture) + duration(pmArrival, pmDeparture);
  }

  public int getHours() { return getTotalMinutes() / 60; }
  public int getMinutesRemainder() { return getTotalMinutes() % 60; }

  public void setTimes(String aa, String ad, String pa, String pd) {
    setAmArrival(aa);
    setAmDeparture(ad);
    setPmArrival(pa);
    setPmDeparture(pd);
  }
}
