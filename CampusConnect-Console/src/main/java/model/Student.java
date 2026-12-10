
package model;

// Student inherits common properties from User
public class Student extends User {

    // Constructor
    public Student(String studentId, String username, String password) {

        // Call parent class constructor
        super(studentId, username, password);
    }

    // Override abstract method from User
    @Override
    public String getRole() {
        return "STUDENT";
    }

    // Display student account information
    public void displayStudentInfo() {
        System.out.println("Student ID: " + getUserId());
        System.out.println("Username: " + getUsername());
        System.out.println("Role: " + getRole());
    }
}
