package com.example.eirelaunch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "job_applications", uniqueConstraints =
        @UniqueConstraint(name = "one_application_per_student", columnNames = {"student_id", "internship_id"}))
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private AppUser student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "internship_id", nullable = false)
    private Internship internship;

    @Column(nullable = false)
    private Instant appliedAt;

    protected JobApplication() {
    }

    public JobApplication(AppUser student, Internship internship) {
        this.student = student;
        this.internship = internship;
        appliedAt = Instant.now();
    }

    public Long getId() { return id; }
    public AppUser getStudent() { return student; }
    public Internship getInternship() { return internship; }
    public Instant getAppliedAt() { return appliedAt; }
}
