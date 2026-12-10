
package main;

import java.util.Scanner;

import model.Student;
import model.Admin;
import model.Complaint;

import service.AuthService;
import service.ComplaintService;
import service.NotificationService;

import exceptions.InvalidComplaintException;
import utils.InputValidator;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);

    private static final AuthService authService = new AuthService();
    private static final ComplaintService complaintService = new ComplaintService();
    private static final NotificationService notificationService =
            new NotificationService();

    public static void main(String[] args) {

        System.out.println("====================================");
        System.out.println("          CAMPUS CONNECT");
        System.out.println(" Anonymous Campus Complaint System");
        System.out.println("====================================");

        while (true) {

            System.out.println("\n1. Student Register");
            System.out.println("2. Student Login");
            System.out.println("3. Admin Login");
            System.out.println("4. Exit");

            System.out.print("Enter your choice: ");
            String choice = scanner.nextLine();

            switch (choice) {

                case "1":
                    registerStudent();
                    break;

                case "2":
                    studentLogin();
                    break;

                case "3":
                    adminLogin();
                    break;

                case "4":
                    System.out.println("Thank you for using CampusConnect!");
                    scanner.close();
                    return;

                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }

    // Student registration
    private static void registerStudent() {

        System.out.println("\n--- STUDENT REGISTRATION ---");

        System.out.print("Enter Student ID: ");
        String studentId = scanner.nextLine();

        System.out.print("Create Username: ");
        String username = scanner.nextLine();

        System.out.print("Create Password: ");
        String password = scanner.nextLine();

        boolean registered = authService.registerStudent(
                studentId, username, password);

        if (registered) {
            System.out.println("Registration successful!");
        } else {
            System.out.println("Registration failed. Check your details.");
        }
    }

    // Student login
    private static void studentLogin() {

        System.out.println("\n--- STUDENT LOGIN ---");

        System.out.print("Enter Username: ");
        String username = scanner.nextLine();

        System.out.print("Enter Password: ");
        String password = scanner.nextLine();

        Student student = authService.loginStudent(username, password);

        if (student == null) {
            System.out.println("Invalid username or password.");
            return;
        }

        System.out.println("Login successful!");
        studentMenu();
    }

    // Student menu
    private static void studentMenu() {

        while (true) {

            System.out.println("\n--- STUDENT MENU ---");
            System.out.println("1. Submit Anonymous Complaint");
            System.out.println("2. Track Complaint");
            System.out.println("3. Logout");

            System.out.print("Enter your choice: ");
            String choice = scanner.nextLine();

            switch (choice) {

                case "1":
                    submitComplaint();
                    break;

                case "2":
                    trackComplaint();
                    break;

                case "3":
                    return;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // Submit anonymous complaint
    private static void submitComplaint() {

        try {

            System.out.println("\n--- SUBMIT COMPLAINT ---");

            System.out.println("Categories:");
            System.out.println("Infrastructure");
            System.out.println("Cleanliness");
            System.out.println("Harassment");
            System.out.println("Academic");
            System.out.println("Other");

            System.out.print("Enter Category: ");
            String category = scanner.nextLine();

            if (!InputValidator.isValidCategory(category)) {
                throw new InvalidComplaintException("Invalid category.");
            }

            System.out.print("Enter Description: ");
            String description = scanner.nextLine();

            if (!InputValidator.isValidDescription(description)) {
                throw new InvalidComplaintException(
                        "Description must contain at least 10 characters.");
            }

            System.out.print("Enter Location: ");
            String location = scanner.nextLine();

            if (!InputValidator.isValidLocation(location)) {
                throw new InvalidComplaintException("Location is required.");
            }

            String complaintId =
                    complaintService.generateComplaintId();

            String trackingCode =
                    complaintService.generateTrackingCode();

            Complaint complaint = new Complaint(
                    complaintId,
                    category.trim(),
                    description.trim(),
                    location.trim(),
                    trackingCode
            );

            complaintService.registerComplaint(complaint);

            notificationService.sendComplaintSubmittedNotification(
                    complaintId);

            System.out.println("YOUR PRIVATE TRACKING CODE: " + trackingCode);
            System.out.println("Save this code safely. It will not be shown again.");

        } catch (InvalidComplaintException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }

    // Track complaint
    private static void trackComplaint() {

        System.out.println("\n--- TRACK COMPLAINT ---");

        System.out.print("Enter Complaint ID: ");
        String complaintId = scanner.nextLine();

        System.out.print("Enter Private Tracking Code: ");
        String trackingCode = scanner.nextLine();

        boolean verified = complaintService.verifyTrackingCode(
                complaintId, trackingCode);

        if (verified) {

            Complaint complaint =
                    complaintService.findComplaintById(complaintId);

            notificationService.sendStatusUpdateNotification(complaint);

        } else {
            System.out.println("Invalid complaint ID or tracking code.");
        }
    }

    // Admin login
    private static void adminLogin() {

        System.out.println("\n--- ADMIN LOGIN ---");

        System.out.print("Enter Admin Username: ");
        String username = scanner.nextLine();

        System.out.print("Enter Admin Password: ");
        String password = scanner.nextLine();

        Admin admin = authService.loginAdmin(username, password);

        if (admin == null) {
            System.out.println("Invalid admin credentials.");
            return;
        }

        System.out.println("Admin login successful!");
        adminMenu();
    }

    // Admin menu
    private static void adminMenu() {

        while (true) {

            System.out.println("\n--- ADMIN MENU ---");
            System.out.println("1. View All Complaints");
            System.out.println("2. Update Complaint Status");
            System.out.println("3. Logout");

            System.out.print("Enter your choice: ");
            String choice = scanner.nextLine();

            switch (choice) {

                case "1":
                    viewComplaints();
                    break;

                case "2":
                    updateComplaintStatus();
                    break;

                case "3":
                    return;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // View all complaints
    private static void viewComplaints() {

        System.out.println("\n--- ALL COMPLAINTS ---");

        if (complaintService.getAllComplaints().isEmpty()) {
            System.out.println("No complaints available.");
            return;
        }

        for (Complaint complaint : complaintService.getAllComplaints()) {
            complaint.displayComplaint();
        }
    }

    // Update complaint status
    private static void updateComplaintStatus() {

        System.out.println("\n--- UPDATE COMPLAINT STATUS ---");

        System.out.print("Enter Complaint ID: ");
        String complaintId = scanner.nextLine();

        System.out.println("Available statuses:");
        System.out.println("PENDING");
        System.out.println("IN PROGRESS");
        System.out.println("RESOLVED");
        System.out.println("REJECTED");

        System.out.print("Enter New Status: ");
        String status = scanner.nextLine();

        boolean updated = complaintService.updateComplaintStatus(
                complaintId, status);

        if (updated) {

            System.out.println("Complaint status updated!");

            Complaint complaint =
                    complaintService.findComplaintById(complaintId);

            notificationService.sendStatusUpdateNotification(complaint);

        } else {
            System.out.println("Invalid complaint ID or status.");
        }
    }
}
