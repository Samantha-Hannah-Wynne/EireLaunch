package com.example.eirelaunch.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

// These fields are reused by student sign-up and the edit-profile form.
public class StudentDetailsForm {

    @NotBlank(message = "Enter your phone number.")
    @Pattern(regexp = "[+0-9() .-]{7,30}", message = "Enter a phone number using 7 to 30 digits, spaces or phone symbols.")
    private String phone;

    @NotBlank(message = "Enter your city or county.")
    @Size(max = 80, message = "Use no more than 80 characters for your location.")
    private String location;

    @NotBlank(message = "Enter your college or university.")
    @Size(max = 120, message = "Use no more than 120 characters for your college.")
    private String college;

    @NotBlank(message = "Enter your course.")
    @Size(max = 120, message = "Use no more than 120 characters for your course.")
    private String course;

    @NotNull(message = "Enter your expected graduation year.")
    @Min(value = 2000, message = "Enter a graduation year between 2000 and 2100.")
    @Max(value = 2100, message = "Enter a graduation year between 2000 and 2100.")
    private Integer graduationYear;

    @URL(protocol = "https", message = "Enter a full HTTPS LinkedIn URL, or leave it blank.")
    @Size(max = 500, message = "Use no more than 500 characters for the link.")
    private String linkedInUrl;

    @URL(protocol = "https", message = "Enter a full HTTPS portfolio URL, or leave it blank.")
    @Size(max = 500, message = "Use no more than 500 characters for the link.")
    private String portfolioUrl;

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = trim(phone); }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = trim(location); }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = trim(college); }
    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = trim(course); }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public String getLinkedInUrl() { return linkedInUrl; }
    public void setLinkedInUrl(String linkedInUrl) { this.linkedInUrl = trim(linkedInUrl); }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = trim(portfolioUrl); }

    private String trim(String value) {
        return value == null ? null : value.strip();
    }
}
