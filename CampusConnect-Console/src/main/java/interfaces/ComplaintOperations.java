
package interfaces;

import model.Complaint;
import java.util.List;

// Interface for complaint management operations
public interface ComplaintOperations {

    // Register a new anonymous complaint
    void registerComplaint(Complaint complaint);

    // Retrieve all complaints
    List<Complaint> getAllComplaints();

    // Search complaint using complaint ID
    Complaint findComplaintById(String complaintId);

    // Update complaint status
    boolean updateComplaintStatus(String complaintId, String newStatus);

}
