package com.example.eirelaunch.form;

import com.example.eirelaunch.model.Internship;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// There is no owner field here: ownership comes from the signed-in account.
public class PostingForm {

    @NotBlank(message = "Enter an internship title.")
    @Size(max = 120, message = "Use no more than 120 characters for the title.")
    private String title;

    @NotBlank(message = "Enter the company name.")
    @Size(max = 120, message = "Use no more than 120 characters for the company.")
    private String company;

    @NotBlank(message = "Enter a location.")
    @Size(max = 80, message = "Use no more than 80 characters for the location.")
    private String location;

    @NotBlank(message = "Enter the duration.")
    @Size(max = 40, message = "Use no more than 40 characters for the duration.")
    private String duration;

    @NotBlank(message = "Describe the role.")
    @Size(max = 2000, message = "Use no more than 2000 characters for the description.")
    private String description;

    private boolean showRecruiter;

    public PostingForm() {
    }

    public PostingForm(Internship internship) {
        title = internship.getTitle();
        company = internship.getCompany();
        location = internship.getLocation();
        duration = internship.getDuration();
        description = internship.getDescription();
        showRecruiter = internship.isShowRecruiter();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company == null ? null : company.strip();
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location == null ? null : location.strip();
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration == null ? null : duration.strip();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.strip();
    }

    public boolean isShowRecruiter() {
        return showRecruiter;
    }

    public void setShowRecruiter(boolean showRecruiter) {
        this.showRecruiter = showRecruiter;
    }
}
