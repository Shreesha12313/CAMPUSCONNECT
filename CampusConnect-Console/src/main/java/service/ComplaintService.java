
package service;

import interfaces.ComplaintOperations;
import model.Complaint;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ComplaintService implements ComplaintOperations {

    private final FileStorageService storage = new FileStorageService();
    private List<Complaint> complaints;

    public ComplaintService() {
        complaints = storage.loadComplaints();
    }

    @Override
    public void registerComplaint(Complaint complaint) {
        if (complaint != null) {
            complaints.add(complaint);
            storage.saveComplaints(complaints);
        }
    }

    @Override
    public List<Complaint> getAllComplaints() {
        return new ArrayList<>(complaints);
    }

    @Override
    public Complaint findComplaintById(String complaintId) {
        for (Complaint complaint : complaints) {
            if (complaint.getComplaintId().equals(complaintId)) {
                return complaint;
            }
        }
        return null;
    }

    @Override
    public boolean updateComplaintStatus(String complaintId, String newStatus) {
        Complaint complaint = findComplaintById(complaintId);

        if (complaint == null || newStatus == null) {
            return false;
        }

        String status = newStatus.trim().toUpperCase();

        if (!status.equals("PENDING")
                && !status.equals("IN PROGRESS")
                && !status.equals("RESOLVED")
                && !status.equals("REJECTED")) {
            return false;
        }

        complaint.setStatus(status);
        storage.saveComplaints(complaints);
        return true;
    }

    public String generateComplaintId() {
        return "CC-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();
    }

    public String generateTrackingCode() {
        return UUID.randomUUID().toString()
                .replace("-", "").substring(0, 12).toUpperCase();
    }

    public boolean verifyTrackingCode(String complaintId, String trackingCode) {
        Complaint complaint = findComplaintById(complaintId);

        if (complaint == null || trackingCode == null) {
            return false;
        }

        return complaint.verifyTrackingCode(trackingCode.trim());
    }
}
