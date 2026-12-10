package com.campusconnect.service;

import com.campusconnect.dto.ApiDtos;
import com.campusconnect.model.Complaint;
import com.campusconnect.repository.ComplaintRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public ComplaintService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    @Transactional
    public ApiDtos.SubmissionResult submit(ApiDtos.ComplaintSubmission request) {
        String trackingCode = generateTrackingCode();
        String complaintId = "CC-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase(Locale.ROOT);
        Complaint complaint = new Complaint(
                complaintId,
                request.category(),
                request.description().trim(),
                request.location().trim(),
                hashTrackingCode(trackingCode));
        complaint.addStatusHistory(Complaint.Status.PENDING);
        complaintRepository.save(complaint);
        return new ApiDtos.SubmissionResult(
                complaintId, trackingCode, "Save both codes now; the private tracking code is shown only once.");
    }

    @Transactional(readOnly = true)
    public ApiDtos.ComplaintView track(String complaintId, String trackingCode) {
        Complaint complaint = complaintRepository.findByComplaintId(complaintId.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint ID or tracking code is invalid."));
        if (!MessageDigest.isEqual(
                complaint.getTrackingCodeHash().getBytes(StandardCharsets.US_ASCII),
                hashTrackingCode(trackingCode.trim()).getBytes(StandardCharsets.US_ASCII))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint ID or tracking code is invalid.");
        }
        return ApiDtos.ComplaintView.from(complaint);
    }

    @Transactional(readOnly = true)
    public Page<Complaint> findAll(Complaint.Category category, Complaint.Status status, String search, int page, int size) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        return complaintRepository.searchComplaints(
                category, status, normalizedSearch,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt")));
    }

    @Transactional
    public ApiDtos.AdminComplaintView updateStatus(String complaintId, Complaint.Status status, String note) {
        Complaint complaint = complaintRepository.findByComplaintId(complaintId.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found."));
        String normalizedNote = note == null || note.isBlank() ? null : note.trim();
        if (complaint.getStatus() != status || normalizedNote != null) {
            complaint.setStatus(status);
            complaint.addStatusHistory(status, normalizedNote);
        }
        return ApiDtos.AdminComplaintView.from(complaintRepository.save(complaint));
    }

    @Transactional(readOnly = true)
    public ApiDtos.DashboardStats getStats() {
        var categories = java.util.Arrays.stream(Complaint.Category.values())
                .map(category -> new ApiDtos.CategoryCount(
                        category.name(), complaintRepository.countByCategory(category)))
                .toList();
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        var monthly = new ArrayList<ApiDtos.MonthlyCount>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = currentMonth.minusMonths(offset);
            Instant start = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            monthly.add(new ApiDtos.MonthlyCount(
                    month.toString(), complaintRepository.countBySubmittedAtGreaterThanEqualAndSubmittedAtLessThan(start, end)));
        }
        return new ApiDtos.DashboardStats(
                complaintRepository.count(),
                complaintRepository.countByStatus(Complaint.Status.PENDING),
                complaintRepository.countByStatus(Complaint.Status.IN_PROGRESS),
                complaintRepository.countByStatus(Complaint.Status.RESOLVED),
                complaintRepository.countByStatus(Complaint.Status.REJECTED),
                categories,
                monthly);
    }

    private String generateTrackingCode() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashTrackingCode(String trackingCode) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(trackingCode.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
