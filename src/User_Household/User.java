package User_Household;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Household-aware User. It extends the GitHub User_Management.User so the basic
 * identity/password logic is shared, while adding email and home management.
 */
public class User extends User_Management.User {
    private final String email;
    private final List<House> homes = new ArrayList<>();

    // Clear order: (userName, email, password)
    public User(String userName, String email, String password) {
        // GitHub User stores password/email/name; adapt our clearer argument order here.
        super(password, email, userName);

        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("userName is required");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email is required");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("password is required");
        }

        this.email = email;
    }

    // Creates a house owned by this user and stores it in the user's homes.
    public House createHome(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("address is required");
        }

        House home = new House(address, this);
        addHome(home); // safe (duplicate guard below), keeps both sides consistent
        return home;
    }

    public void addHome(House house) {
        if (house == null) {
            return;
        }
        // Prevent the same house from being added twice.
        if (!homes.contains(house)) {
            homes.add(house);
        }
    }

    public void removeHome(House house) {
        if (house == null) {
            return;
        }
        // contains()/remove() use House.equals(), so identity stays based on house_id.
        homes.remove(house);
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

    // Return a read-only view so outside code cannot modify the list directly.
    public List<House> getHomes() {
        return Collections.unmodifiableList(homes);
    }

    public String getEmail() {
        return email;
    }

    // Identity is based on the id from User_Management.User (important for contains()).
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User other = (User) o;
        return Objects.equals(getUser_id(), other.getUser_id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getUser_id());
    }

    @Override
    public String toString() {
        return "User ID: " + getUser_id()
                + ", Username: " + getUser_name()
                + ", Email: " + email
                + ", No. of homes: " + homes.size();
    }
}
