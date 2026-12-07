package com.example.eirelaunch.model;

// A safe copy for pages: it never contains the recruiter's account or password hash.
public class InternshipView {

    private final Long id;
    private final String title;
    private final String company;
    private final String location;
    private final String duration;
    private final String description;
    private final boolean closed;
    private String recruiterName;
    private String recruiterEmail;

    public InternshipView(Internship internship) {
        id = internship.getId();
        title = internship.getTitle();
        company = internship.getCompany();
        location = internship.getLocation();
        duration = internship.getDuration();
        description = internship.getDescription();
        closed = internship.isClosed();

        // Hidden identity stays out of the page data, not just out of sight with CSS.
        if (internship.isShowRecruiter() && internship.getRecruiter() != null) {
            recruiterName = internship.getRecruiter().getFullName();
            recruiterEmail = internship.getRecruiter().getEmail();
        }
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

    public boolean isClosed() {
        return closed;
    }

    public String getRecruiterName() {
        return recruiterName;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }
}
