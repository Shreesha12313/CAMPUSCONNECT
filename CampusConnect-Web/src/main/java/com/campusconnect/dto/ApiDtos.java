package com.campusconnect.dto;

import com.campusconnect.model.Complaint;
import com.campusconnect.model.ComplaintStatusHistory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 40)
            @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Use letters, numbers, dots, underscores or hyphens.")
            String username,
            @NotBlank @Size(min = 10, max = 72) String password) {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 60) String username,
            @NotBlank @Size(max = 72) String password) {
    }

    public record ComplaintSubmission(
            @NotNull Complaint.Category category,
            @NotBlank @Size(min = 10, max = 5000) String description,
            @NotBlank @Size(max = 180) String location) {
    }

    public record TrackRequest(
            @NotBlank @Size(max = 20) String complaintId,
            @NotBlank @Size(max = 100) String trackingCode) {
    }

    public record StatusUpdate(
            @NotNull Complaint.Status status,
            @Size(max = 1000) String note) {
    }

    public record UserView(String username, String role) {
    }

    public record SubmissionResult(String complaintId, String trackingCode, String message) {
    }

    public record StatusEvent(String status, Instant changedAt, String note) {
        public static StatusEvent from(ComplaintStatusHistory history) {
            return new StatusEvent(history.getStatus().name(), history.getChangedAt(), history.getNote());
        }
    }

    public record ComplaintView(
            String complaintId,
            String category,
            String description,
            String location,
            String status,
            Instant submittedAt,
            List<StatusEvent> history) {
        public static ComplaintView from(Complaint complaint) {
            return new ComplaintView(
                    complaint.getComplaintId(),
                    complaint.getCategory().name(),
                    complaint.getDescription(),
                    complaint.getLocation(),
                    complaint.getStatus().name(),
                    complaint.getSubmittedAt(),
                    complaint.getStatusHistory().stream().map(StatusEvent::from).toList());
        }
    }

    public record AdminComplaintView(
            String complaintId,
            String category,
            String description,
            String location,
            String status,
            Instant submittedAt) {
        public static AdminComplaintView from(Complaint complaint) {
            return new AdminComplaintView(
                    complaint.getComplaintId(),
                    complaint.getCategory().name(),
                    complaint.getDescription(),
                    complaint.getLocation(),
                    complaint.getStatus().name(),
                    complaint.getSubmittedAt());
        }
    }

    public record ComplaintPage(List<AdminComplaintView> complaints, int page, int size, long totalElements, int totalPages) {
    }

    public record CategoryCount(String category, long count) {
    }

    public record MonthlyCount(String month, long count) {
    }

    public record DashboardStats(
            long total,
            long pending,
            long inProgress,
            long resolved,
            long rejected,
            List<CategoryCount> categories,
            List<MonthlyCount> monthly) {
    }

    public record ErrorResponse(String message, Instant timestamp) {
    }
}
