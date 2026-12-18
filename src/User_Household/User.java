package User_Household;

import Core_Contracts.IdGenerator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

/** Account and household member. Password material is never stored in plain text. */
public class User {
    private final String userId = IdGenerator.newId();
    private final String userName;
    private final String email;
    private final byte[] passwordSalt;
    private final byte[] passwordHash;
    private final HashMap<String, House> homesById = new HashMap<>();

    public User(String userName, String email, String password) {
        if (userName == null || userName.equals("")) { throw new IllegalArgumentException("userName is required"); }
        if (email == null || email.equals("")) { throw new IllegalArgumentException("email is required"); }
        if (password == null || password.equals("")) { throw new IllegalArgumentException("password is required"); }
        this.userName = userName;
        this.email = email;
        this.passwordSalt = PasswordHasher.newSalt();
        this.passwordHash = PasswordHasher.hash(password, passwordSalt);
    }

    public boolean checkPassword(String password) { return PasswordHasher.verify(password, passwordSalt, passwordHash); }
    public House createHome(String address) {
        House home = new House(address, this);
        addHome(home);
        return home;
    }
    public boolean addHome(House house) {
        return house != null && !homesById.containsKey(house.getHouseId()) && homesById.put(house.getHouseId(), house) != null;
    }
    public boolean removeHome(House house) { return house != null && homesById.remove(house.getHouseId()) != null; }
    public House findHomeById(String houseId) { return houseId == null ? null : homesById.get(houseId); }
    public ArrayList<String> getHomeIds() { return new ArrayList<>(homesById.keySet()); }
    public List<House> getHomes() { return new ArrayList<>(homesById.values()); }
    public String getUser_id() { return userId; }
    public String getUser_name() { return userName; }
    public String getEmail() { return email; }
    public String getPassword() { return "********"; }

    @Override
    public boolean equals(Object other) {
        if (this == other) { return true; }
        if (!(other instanceof User)) { return false; }
        return Objects.equals(userId, ((User) other).userId);
    }

    @Override
    public int hashCode() { return Objects.hash(userId); }

    @Override
    public String toString() {
        return "User ID: " + userId + ", Username: " + userName
                + ", Email: " + email + ", Homes: " + homesById.size();
    }
}
