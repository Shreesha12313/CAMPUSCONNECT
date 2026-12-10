
package model;

// Admin inherits common properties from User
public class Admin extends User {

    // Constructor
    public Admin(String adminId, String username, String password) {

        // Call parent class constructor
        super(adminId, username, password);
    }

    // Override the abstract method
    @Override
    public String getRole() {
        return "ADMIN";
    }

    // Display admin information
    public void displayAdminInfo() {
        System.out.println("Admin ID: " + getUserId());
        System.out.println("Username: " + getUsername());
        System.out.println("Role: " + getRole());
    }
}
