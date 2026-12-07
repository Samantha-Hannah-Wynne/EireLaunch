package com.example.eirelaunch.form;

import com.example.eirelaunch.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

// Keep form input separate from the account we save in the database.
public class RegistrationForm {

    @NotBlank(message = "Enter your full name.")
    @Size(max = 100, message = "Use no more than 100 characters for your name.")
    private String fullName;

    @NotBlank(message = "Enter your email address.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 254, message = "Use no more than 254 characters for your email.")
    private String email;

    @NotBlank(message = "Enter a password.")
    @Size(min = 12, max = 72, message = "Use between 12 and 72 characters for your password.")
    private String password;

    @NotNull(message = "Choose Student, Recruiter or Lecturer / Professor.")
    private Role role;

    // Recruiters do not need student details or a CV.
    @NotNull(message = "Complete the student details.")
    private StudentDetailsForm studentDetails = new StudentDetailsForm();
    private MultipartFile cv;

    public StudentDetailsForm getStudentDetails() { return studentDetails; }
    public void setStudentDetails(StudentDetailsForm studentDetails) { this.studentDetails = studentDetails; }
    public MultipartFile getCv() { return cv; }
    public void setCv(MultipartFile cv) { this.cv = cv; }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? null : fullName.strip();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
