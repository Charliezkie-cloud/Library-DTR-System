package Models;

public class StaffAccount extends UserAccount {
  public StaffAccount(String username, String salt, String hash, String fullName, String section) {
    super(username, salt, hash, fullName, section);
  }

  @Override
  public String getRoleName() {
    return "Library Staff";
  }
}
