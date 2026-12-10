package com.campusconnect.repository;

import com.campusconnect.model.Complaint;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Optional<Complaint> findByComplaintId(String complaintId);

    @Query("""
        select c from Complaint c
        where (:category is null or c.category = :category)
          and (:status is null or c.status = :status)
          and (:search is null or lower(c.complaintId) like lower(concat('%', :search, '%')))
        """)
    Page<Complaint> searchComplaints(
            @Param("category") Complaint.Category category,
            @Param("status") Complaint.Status status,
            @Param("search") String search,
            Pageable pageable);

    long countByStatus(Complaint.Status status);

    long countByCategory(Complaint.Category category);

    long countBySubmittedAtGreaterThanEqualAndSubmittedAtLessThan(Instant from, Instant to);
}
