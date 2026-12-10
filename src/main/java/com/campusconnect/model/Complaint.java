package com.campusconnect.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.OrderBy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "complaints")
public class Complaint {

    public enum Category {
        INFRASTRUCTURE, CLEANLINESS, HARASSMENT, ACADEMIC, OTHER
    }

    public enum Status {
        PENDING, IN_PROGRESS, RESOLVED, SOLVED, REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String complaintId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private Category category;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 180)
    private String location;

    @Column(name = "tracking_code_hash", nullable = false, length = 64)
    private String trackingCodeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    @Column(nullable = false, updatable = false)
    private Instant submittedAt;

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("changedAt ASC")
    private List<ComplaintStatusHistory> statusHistory = new ArrayList<>();

    protected Complaint() {
    }

    public Complaint(String complaintId, Category category, String description, String location, String trackingCodeHash) {
        this.complaintId = complaintId;
        this.category = category;
        this.description = description;
        this.location = location;
        this.trackingCodeHash = trackingCodeHash;
        this.status = Status.PENDING;
    }

    @PrePersist
    void setSubmittedAt() {
        submittedAt = Instant.now();
    }

    public void addStatusHistory(Status status) {
        addStatusHistory(status, null);
    }

    public void addStatusHistory(Status status, String publicNote) {
        statusHistory.add(new ComplaintStatusHistory(this, status, publicNote));
    }

    public Long getId() {
        return id;
    }

    public String getComplaintId() {
        return complaintId;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getTrackingCodeHash() {
        return trackingCodeHash;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public List<ComplaintStatusHistory> getStatusHistory() {
        return statusHistory;
    }
}
