
package service;

import model.Complaint;

// Handles complaint status notifications
public class NotificationService {

    // Notify student when complaint is submitted
    public void sendComplaintSubmittedNotification(String complaintId) {
        System.out.println("\n================================");
        System.out.println("Complaint submitted successfully!");
        System.out.println("Complaint ID: " + complaintId);
        System.out.println("Please save your complaint ID and tracking code.");
        System.out.println("================================");
    }

    // Notify student when complaint status changes
    public void sendStatusUpdateNotification(Complaint complaint) {

        if (complaint == null) {
            System.out.println("Complaint not found.");
            return;
        }

        System.out.println("\n================================");
        System.out.println("COMPLAINT STATUS UPDATE");
        System.out.println("Complaint ID: " + complaint.getComplaintId());
        System.out.println("New Status: " + complaint.getStatus());
        System.out.println("================================");
    }
}
