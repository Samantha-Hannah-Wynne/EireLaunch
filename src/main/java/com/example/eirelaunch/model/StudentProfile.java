package com.example.eirelaunch.model;

import com.example.eirelaunch.form.StudentDetailsForm;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;

@Entity
public class StudentProfile {

    @Id
    private Long id;

    // Sharing the account ID gives each student one matching profile row.
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(nullable = false, length = 100)
    private String fullName;
    @Column(nullable = false, length = 254)
    private String contactEmail;
    @Column(nullable = false, length = 30)
    private String phone;
    @Column(nullable = false, length = 80)
    private String location;
    @Column(nullable = false, length = 120)
    private String college;
    @Column(nullable = false, length = 120)
    private String course;
    @Column(nullable = false)
    private Integer graduationYear;
    @Column(length = 500)
    private String linkedInUrl;
    @Column(length = 500)
    private String portfolioUrl;

    // Keep the PDF inside the database rather than in a public/static folder.
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "cv_content", nullable = false)
    private byte[] cvContent;

    protected StudentProfile() {
    }

    public StudentProfile(AppUser user, String fullName, String contactEmail,
                          StudentDetailsForm details, byte[] cvContent) {
        this.user = user;
        this.cvContent = cvContent;
        update(fullName, contactEmail, details);
    }

    public void update(String fullName, String contactEmail, StudentDetailsForm details) {
        this.fullName = fullName;
        this.contactEmail = contactEmail;
        phone = details.getPhone();
        location = details.getLocation();
        college = details.getCollege();
        course = details.getCourse();
        graduationYear = details.getGraduationYear();
        linkedInUrl = details.getLinkedInUrl();
        portfolioUrl = details.getPortfolioUrl();
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getContactEmail() { return contactEmail; }
    public String getPhone() { return phone; }
    public String getLocation() { return location; }
    public String getCollege() { return college; }
    public String getCourse() { return course; }
    public Integer getGraduationYear() { return graduationYear; }
    public String getLinkedInUrl() { return linkedInUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public byte[] getCvContent() { return cvContent; }
    public void setCvContent(byte[] cvContent) { this.cvContent = cvContent; }
}
