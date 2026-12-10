
package model;

// Abstract parent class for Student and Admin
public abstract class User {

    // Encapsulation: private data members
    private String userId;
    private String username;
    private String password;

    // Constructor
    public User(String userId, String username, String password) {
        this.userId = userId;
        this.username = username;
        this.password = password;
    }

    // Getter for User ID
    public String getUserId() {
        return userId;
    }

    // Getter for Username
    public String getUsername() {
        return username;
    }

    // Verify login password
    public boolean verifyPassword(String inputPassword) {
        return password.equals(inputPassword);
    }

    // Abstract method
    public abstract String getRole();

}
