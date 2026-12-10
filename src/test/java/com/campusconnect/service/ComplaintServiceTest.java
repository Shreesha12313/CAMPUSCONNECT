package com.campusconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.campusconnect.dto.ApiDtos;
import com.campusconnect.model.Complaint;
import com.campusconnect.repository.ComplaintRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTest {

    @Mock
    private ComplaintRepository complaintRepository;

    @InjectMocks
    private ComplaintService complaintService;

    @Test
    void submitStoresOnlyTrackingHashAndTrackingRequiresThePrivateCode() {
        ArgumentCaptor<Complaint> savedComplaint = ArgumentCaptor.forClass(Complaint.class);
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiDtos.SubmissionResult result = complaintService.submit(new ApiDtos.ComplaintSubmission(
                Complaint.Category.CLEANLINESS,
                "The library water dispenser is out of service.",
                "Library north entrance"));
        org.mockito.Mockito.verify(complaintRepository).save(savedComplaint.capture());

        Complaint complaint = savedComplaint.getValue();
        assertEquals(64, complaint.getTrackingCodeHash().length());
        assertNotEquals(result.trackingCode(), complaint.getTrackingCodeHash());
        assertEquals(Complaint.Status.PENDING, complaint.getStatus());
        assertEquals(1, complaint.getStatusHistory().size());

        when(complaintRepository.findByComplaintId(result.complaintId())).thenReturn(Optional.of(complaint));
        assertEquals(result.complaintId(), complaintService.track(result.complaintId(), result.trackingCode()).complaintId());
        ResponseStatusException invalidCode = assertThrows(
                ResponseStatusException.class,
                () -> complaintService.track(result.complaintId(), "not-the-private-code"));
        assertTrue(invalidCode.getStatusCode().is4xxClientError());
    }

    @Test
    void adminCanAddStudentVisibleSolutionNoteToStatusHistory() {
        Complaint complaint = new Complaint(
                "CC-123456789012",
                Complaint.Category.INFRASTRUCTURE,
                "The library water dispenser is out of service.",
                "Library north entrance",
                "a".repeat(64));
        complaint.addStatusHistory(Complaint.Status.PENDING);
        when(complaintRepository.findByComplaintId(complaint.getComplaintId())).thenReturn(Optional.of(complaint));
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(invocation -> invocation.getArgument(0));

        complaintService.updateStatus(complaint.getComplaintId(), Complaint.Status.RESOLVED, "The dispenser has been repaired.");

        assertEquals(2, complaint.getStatusHistory().size());
        assertEquals(Complaint.Status.RESOLVED, complaint.getStatusHistory().get(1).getStatus());
        assertEquals("The dispenser has been repaired.", complaint.getStatusHistory().get(1).getPublicNote());
    }
}
