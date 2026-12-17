package User_Management;

import java.util.UUID;

public class User {
    private final String user_id;
    private final String user_name;
    private final String password;

    public User(String password, String email, String user_name) {
        this.user_id = UUID.randomUUID().toString();
        this.user_name = user_name;
        this.password = password;
    }

//    // Creates a house owned by this user (no hardcoded address, no redundant owner argument)
//    public House createHome(String address) {
//        return new House(address, this);
//    }

    public boolean checkPassword(String password) {
        return this.password.equals(password);
    }

    //Getters
    public String getUser_id() {
        return user_id;
    }
    public String getUser_name() {
        return user_name;
    }
    public String getPassword() {
        return password;
    }

    //Overriding toString
    @Override
    public String toString() {
        return "Auth.User ID: " + user_id + ", Username: " + user_name;
    }
}
