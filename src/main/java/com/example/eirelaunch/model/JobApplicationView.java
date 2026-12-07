package com.example.eirelaunch.model;

import java.time.Instant;

// Only students and the owning recruiter receive these application details.
public class JobApplicationView {

    private final Long id;
    private final Long internshipId;
    private final String title;
    private final String company;
    private final boolean closed;
    private final Instant appliedAt;
    private final String studentName;
    private final Double averageRating;
    private final int reviewCount;

    public JobApplicationView(JobApplication application, StudentProfile profile,
                              Double averageRating, int reviewCount) {
        id = application.getId();
        internshipId = application.getInternship().getId();
        title = application.getInternship().getTitle();
        company = application.getInternship().getCompany();
        closed = application.getInternship().isClosed();
        appliedAt = application.getAppliedAt();
        studentName = profile.getFullName();
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
    }

    public Long getId() { return id; }
    public Long getInternshipId() { return internshipId; }
    public String getTitle() { return title; }
    public String getCompany() { return company; }
    public boolean isClosed() { return closed; }
    public Instant getAppliedAt() { return appliedAt; }
    public String getStudentName() { return studentName; }
    public Double getAverageRating() { return averageRating; }
    public int getReviewCount() { return reviewCount; }
}
