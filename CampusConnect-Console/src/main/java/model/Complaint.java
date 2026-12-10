
package model;

import java.time.LocalDateTime;
import java.io.Serializable;

public class Complaint implements Serializable {

    private static final long serialVersionUID = 1L;

    private String complaintId;
    private String category;
    private String description;
    private String location;
    private String status;
    private String trackingCode;
    private LocalDateTime submittedAt;

    public Complaint(String complaintId, String category,
                     String description, String location,
                     String trackingCode) {

        this.complaintId = complaintId;
        this.category = category;
        this.description = description;
        this.location = location;
        this.trackingCode = trackingCode;
        this.status = "PENDING";
        this.submittedAt = LocalDateTime.now();
    }

    public String getComplaintId() {
        return complaintId;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean verifyTrackingCode(String inputCode) {
        return trackingCode.equals(inputCode);
    }

    public void displayComplaint() {
        System.out.println("--------------------------------");
        System.out.println("Complaint ID: " + complaintId);
        System.out.println("Category: " + category);
        System.out.println("Description: " + description);
        System.out.println("Location: " + location);
        System.out.println("Submitted At: " + submittedAt);
        System.out.println("Status: " + status);
        System.out.println("--------------------------------");
    }
}
