package Models;

import java.util.Objects;

public abstract class UserAccount {
  private final String username;
  private final String passwordSalt;
  private final String passwordHash;
  private final String fullName;
  private final String section;

  protected UserAccount(String username, String passwordSalt, String passwordHash,
                        String fullName, String section) {
    this.username = Objects.requireNonNull(username);
    this.passwordSalt = Objects.requireNonNull(passwordSalt);
    this.passwordHash = Objects.requireNonNull(passwordHash);
    this.fullName = Objects.requireNonNull(fullName);
    this.section = Objects.requireNonNull(section);
  }

  public String getUsername() { return username; }
  public String getPasswordSalt() { return passwordSalt; }
  public String getPasswordHash() { return passwordHash; }
  public String getFullName() { return fullName; }
  public String getSection() { return section; }

  public abstract String getRoleName();
}
