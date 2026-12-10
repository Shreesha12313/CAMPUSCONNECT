package com.campusconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
    void adminStatusUpdateRecordsANoteWithoutExposingTrackingCode() {
        ArgumentCaptor<Complaint> savedComplaint = ArgumentCaptor.forClass(Complaint.class);
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ApiDtos.SubmissionResult submission = complaintService.submit(new ApiDtos.ComplaintSubmission(
                Complaint.Category.INFRASTRUCTURE,
                "The lights in the east stairwell are not working.",
                "East stairwell"));
        verify(complaintRepository).save(savedComplaint.capture());
        Complaint complaint = savedComplaint.getValue();
        when(complaintRepository.findByComplaintId(complaint.getComplaintId())).thenReturn(Optional.of(complaint));

        ApiDtos.AdminComplaintView result = complaintService.updateStatus(
                complaint.getComplaintId(), Complaint.Status.IN_PROGRESS, "Facilities team has been assigned.");

        assertEquals(Complaint.Status.IN_PROGRESS.name(), result.status());
        assertEquals(2, complaint.getStatusHistory().size());
        assertEquals("Facilities team has been assigned.", complaint.getStatusHistory().get(1).getNote());
        assertFalse(result.toString().contains(submission.trackingCode()));
        assertEquals("Facilities team has been assigned.", complaintService
                .track(submission.complaintId(), submission.trackingCode()).history().get(1).note());
        verify(complaintRepository, times(2)).save(complaint);
    }
}
