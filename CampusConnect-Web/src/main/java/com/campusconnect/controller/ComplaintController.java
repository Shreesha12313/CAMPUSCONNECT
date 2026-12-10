package com.campusconnect.controller;

import com.campusconnect.dto.ApiDtos;
import com.campusconnect.model.Complaint;
import com.campusconnect.service.ComplaintService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping("/complaints")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.SubmissionResult submit(@Valid @RequestBody ApiDtos.ComplaintSubmission request) {
        return complaintService.submit(request);
    }

    @PostMapping("/complaints/track")
    public ApiDtos.ComplaintView track(@Valid @RequestBody ApiDtos.TrackRequest request) {
        return complaintService.track(request.complaintId(), request.trackingCode());
    }

    @GetMapping("/admin/complaints")
    public ApiDtos.ComplaintPage list(
            @RequestParam(required = false) Complaint.Category category,
            @RequestParam(required = false) Complaint.Status status,
            @RequestParam(required = false) @Size(max = 30) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100.");
        }
        Page<Complaint> result = complaintService.findAll(category, status, search, page, size);
        return new ApiDtos.ComplaintPage(
                result.getContent().stream().map(ApiDtos.AdminComplaintView::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @GetMapping("/admin/stats")
    public ApiDtos.DashboardStats stats() {
        return complaintService.getStats();
    }

    @PutMapping("/admin/complaints/{complaintId}/status")
    public ApiDtos.AdminComplaintView updateStatus(
            @PathVariable @Size(max = 20) String complaintId,
            @Valid @RequestBody ApiDtos.StatusUpdate request) {
        return complaintService.updateStatus(complaintId, request.status(), request.note());
    }
}
