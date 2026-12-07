package com.example.eirelaunch.form;

import com.example.eirelaunch.model.StudentProfile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public class StudentProfileForm extends StudentDetailsForm {

    @NotBlank(message = "Enter your full name.")
    @Size(max = 100, message = "Use no more than 100 characters for your name.")
    private String fullName;

    @NotBlank(message = "Enter your contact email.")
    @Email(message = "Enter a valid contact email.")
    @Size(max = 254, message = "Use no more than 254 characters for your email.")
    private String contactEmail;

    private MultipartFile cv;

    public StudentProfileForm() {
    }

    public StudentProfileForm(StudentProfile profile) {
        fullName = profile.getFullName();
        contactEmail = profile.getContactEmail();
        setPhone(profile.getPhone());
        setLocation(profile.getLocation());
        setCollege(profile.getCollege());
        setCourse(profile.getCourse());
        setGraduationYear(profile.getGraduationYear());
        setLinkedInUrl(profile.getLinkedInUrl());
        setPortfolioUrl(profile.getPortfolioUrl());
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName == null ? null : fullName.strip(); }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String email) { this.contactEmail = email == null ? null : email.strip(); }
    public MultipartFile getCv() { return cv; }
    public void setCv(MultipartFile cv) { this.cv = cv; }
}
