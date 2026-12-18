package User_Household;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Account + household owner. This is the single User model used by the project.
 * Passwords are stored as salted PBKDF2 hashes, never as plain text.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String user_id;
    private final String userName;
    private final String email;
    private final byte[] passwordSalt;
    private final byte[] passwordHash;
    private final ArrayList<House> homes = new ArrayList<>();

    // Clear order: (userName, email, password)
    public User(String userName, String email, String password) {
        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("userName is required");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email is required");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("password is required");
        }

        this.user_id = UUID.randomUUID().toString();
        this.userName = userName;
        this.email = email;
        this.passwordSalt = PasswordHasher.newSalt();
        this.passwordHash = PasswordHasher.hash(password, passwordSalt);
    }

    public boolean checkPassword(String inputPassword) {
        return PasswordHasher.verify(inputPassword, passwordSalt, passwordHash);
    }

    // Creates a house owned by this user and stores it in the user's homes.
    public House createHome(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("address is required");
        }

        House home = new House(address, this);
        addHome(home); // duplicate guard keeps both sides consistent
        return home;
    }

    public boolean addHome(House house) {
        if (house == null) {
            throw new IllegalArgumentException("house is required");
        }
        if (homes.contains(house)) {
            return false;
        }
        return homes.add(house);
    }

    public boolean removeHome(House house) {
        if (house == null) {
            throw new IllegalArgumentException("house is required");
        }
        return homes.remove(house);
    }

    public House findHomeById(String houseId) {
        if (houseId == null) {
            return null;
        }
        for (House home : homes) {
            if (houseId.equals(home.getHouse_id())) {
                return home;
            }
        }
        return null;
    }

    // Read-only view so outside code cannot modify the list directly.
    public List<House> getHomes() {
        return Collections.unmodifiableList(homes);
    }

    public String getUser_id() {
        return user_id;
    }

    public String getUser_name() {
        return userName;
    }

    public String getEmail() {
        return email;
    }

    /** Never expose the stored secret; authentication goes through checkPassword. */
    public String getPassword() {
        return "********";
    }

    public byte[] getPasswordSalt() {
        return passwordSalt.clone();
    }

    public byte[] getPasswordHash() {
        return passwordHash.clone();
    }

    // Identity is based on user_id (important for membership checks / contains()).
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User other = (User) o;
        return Objects.equals(user_id, other.user_id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(user_id);
    }

    @Override
    public String toString() {
        return "User ID: " + user_id
                + ", Username: " + userName
                + ", Email: " + email
                + ", No. of homes: " + homes.size();
    }
}