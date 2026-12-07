package com.example.eirelaunch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

// One row represents a student's review request to a lecturer, plus the rating once completed.
@Entity
@Table(name = "professor_reviews", uniqueConstraints =
        @UniqueConstraint(name = "one_review_per_lecturer", columnNames = {"student_id", "lecturer_id"}))
public class ProfessorReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private AppUser student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "lecturer_id", nullable = false)
    private AppUser lecturer;

    // Null while waiting for the lecturer; 1 to 5 once submitted.
    private Integer rating;

    @Column(length = 2000)
    private String comment;

    @Column(nullable = false)
    private Instant requestedAt;

    private Instant reviewedAt;

    protected ProfessorReview() {
    }

    public ProfessorReview(AppUser student, AppUser lecturer) {
        this.student = student;
        this.lecturer = lecturer;
        this.requestedAt = Instant.now();
    }

    public void complete(int rating, String comment) {
        this.rating = rating;
        this.comment = comment;
        this.reviewedAt = Instant.now();
    }

    public boolean isCompleted() {
        return rating != null;
    }

    // Build a simple text star bar such as ★★★★☆ for HTML pages.
    public String getStars() {
        if (rating == null) {
            return "";
        }
        StringBuilder stars = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            stars.append(i <= rating ? "★" : "☆");
        }
        return stars.toString();
    }

    public Long getId() { return id; }
    public Long studentId() { return student.getId(); }
    public String getStudentName() { return student.getFullName(); }
    public String getStudentEmail() { return student.getEmail(); }
    public Long lecturerId() { return lecturer.getId(); }
    public String getLecturerName() { return lecturer.getFullName(); }
    public String getLecturerEmail() { return lecturer.getEmail(); }
    public Integer getRating() { return rating; }
    public String getComment() { return comment; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
}
