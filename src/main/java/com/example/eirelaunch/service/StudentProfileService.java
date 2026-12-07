package com.example.eirelaunch.service;

import com.example.eirelaunch.form.StudentProfileForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@Transactional
public class StudentProfileService {

    private static final Logger log = LoggerFactory.getLogger(StudentProfileService.class);
    private final AccountService accounts;
    private final StudentProfileRepository profiles;
    private final CvService cvService;

    public StudentProfileService(AccountService accounts, StudentProfileRepository profiles, CvService cvService) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.cvService = cvService;
    }

    @Transactional(readOnly = true)
    public StudentProfileForm getMyProfile() {
        AppUser student = currentStudent();
        Optional<StudentProfile> existing = profiles.findById(student.getId());
        if (existing.isPresent()) {
            return new StudentProfileForm(existing.get());
        }
        StudentProfileForm form = new StudentProfileForm();
        form.setFullName(student.getFullName());
        form.setContactEmail(student.getEmail());
        return form;
    }

    @Transactional(readOnly = true)
    public boolean hasCv() {
        return profiles.existsById(currentStudent().getId());
    }

    public void updateMyProfile(StudentProfileForm form) {
        AppUser student = currentStudent();
        Optional<StudentProfile> existing = profiles.findById(student.getId());

        byte[] replacement = null;
        if (form.getCv() != null && !form.getCv().isEmpty()) {
            replacement = cvService.validateAndRead(form.getCv());
        } else if (existing.isEmpty()) {
            throw new IllegalArgumentException("Upload your CV as a PDF.");
        }

        StudentProfile profile;
        if (existing.isPresent()) {
            profile = existing.get();
            profile.update(form.getFullName(), form.getContactEmail(), form);
            if (replacement != null) {
                profile.setCvContent(replacement);
            }
        } else {
            profile = new StudentProfile(student, form.getFullName(), form.getContactEmail(), form, replacement);
        }
        profiles.save(profile);
        log.info("Updated profile for student {}", student.getId());
    }

    @Transactional(readOnly = true)
    public byte[] getMyCv() {
        return profiles.findById(currentStudent().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CV not found."))
                .getCvContent();
    }

    private AppUser currentStudent() {
        AppUser student = accounts.getSignedInUser();
        if (student.getRole() != Role.STUDENT) {
            throw new AccessDeniedException("A student account is required.");
        }
        return student;
    }
}
