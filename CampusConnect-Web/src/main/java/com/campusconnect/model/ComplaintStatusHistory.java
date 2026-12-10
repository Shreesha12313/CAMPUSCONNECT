package com.campusconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "complaint_status_history")
public class ComplaintStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Complaint.Status status;

    @Column(nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 1000)
    private String note;

    protected ComplaintStatusHistory() {
    }

    public ComplaintStatusHistory(Complaint complaint, Complaint.Status status, String note) {
        this.complaint = complaint;
        this.status = status;
        this.note = note;
    }

    @PrePersist
    void setChangedAt() {
        changedAt = Instant.now();
    }

    public Complaint.Status getStatus() {
        return status;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getNote() {
        return note;
    }
}
