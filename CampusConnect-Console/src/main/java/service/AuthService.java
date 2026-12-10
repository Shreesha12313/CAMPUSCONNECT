
package service;

import model.Student;
import model.Admin;

import java.util.ArrayList;
import java.util.List;

public class AuthService {

    private final List<Student> students = new ArrayList<>();

    private final Admin admin;

    // Default admin account for project demonstration
    public AuthService() {
        admin = new Admin("ADMIN001", "admin", "admin123");
    }

    // Register a student
    public boolean registerStudent(
            String studentId, String username, String password) {

        if (studentId == null || username == null || password == null
                || studentId.trim().isEmpty()
                || username.trim().isEmpty()
                || password.trim().isEmpty()) {
            return false;
        }

        for (Student student : students) {

            if (student.getUserId().equalsIgnoreCase(studentId.trim())
                    || student.getUsername().equalsIgnoreCase(username.trim())) {
                return false;
            }
        }

        students.add(new Student(
                studentId.trim(),
                username.trim(),
                password
        ));

        return true;
    }

    // Student login
    public Student loginStudent(String username, String password) {

        if (username == null || password == null) {
            return null;
        }

        for (Student student : students) {

            if (student.getUsername().equalsIgnoreCase(username.trim())
                    && student.verifyPassword(password)) {
                return student;
            }
        }

        return null;
    }

    // Admin login
    public Admin loginAdmin(String username, String password) {

        if (username == null || password == null) {
            return null;
        }

        if (admin.getUsername().equalsIgnoreCase(username.trim())
                && admin.verifyPassword(password)) {
            return admin;
        }

        return null;
    }
}
