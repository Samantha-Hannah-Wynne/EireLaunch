package com.example.eirelaunch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

// Each Internship object represents one row in the internship table.
@Entity
public class Internship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 120)
    private String company;

    @Column(nullable = false, length = 80)
    private String location;

    @Column(nullable = false, length = 40)
    private String duration;

    @Column(nullable = false, length = 2000)
    private String description;

    // Each internship posting belongs to the recruiter account that created it.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recruiter_id")
    private AppUser recruiter;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean closed;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean showRecruiter;

    // JPA needs an empty constructor when loading records from the database.
    protected Internship() {
    }

    public Internship(String title, String company, String location,
                      String duration, String description) {
        this.title = title;
        this.company = company;
        this.location = location;
        this.duration = duration;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCompany() {
        return company;
    }

    public String getLocation() {
        return location;
    }

    public String getDuration() {
        return duration;
    }

    public String getDescription() {
        return description;
    }

    public AppUser getRecruiter() {
        return recruiter;
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean isShowRecruiter() {
        return showRecruiter;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setRecruiter(AppUser recruiter) {
        this.recruiter = recruiter;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    public void setShowRecruiter(boolean showRecruiter) {
        this.showRecruiter = showRecruiter;
    }
}
