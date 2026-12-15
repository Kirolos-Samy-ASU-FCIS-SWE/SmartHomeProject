import java.util.UUID;

public class User {
    private String user_id;
    private String password;
    private String email;
    private String user_name;

    public User(String password, String email, String user_name) {
        this.user_id = UUID.randomUUID().toString();
        this.password = password;
        this.email = email;
        this.user_name = user_name;
    }

    // Creates a house owned by this user (no hardcoded address, no redundant owner argument)
    public House createHome(String address) {
        return new House(address, this);
    }

    public String getUser_id() {
        return user_id;
    }

    public String getUser_name() {
        return user_name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public String toString() {
        return "User ID: " + user_id + ", Username: " + user_name + ", Email: " + email;
    }
}
