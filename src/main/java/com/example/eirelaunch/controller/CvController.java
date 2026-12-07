package com.example.eirelaunch.controller;

import com.example.eirelaunch.service.ApplicationService;
import com.example.eirelaunch.service.StudentProfileService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class CvController {

    private final StudentProfileService profiles;
    private final ApplicationService applications;

    public CvController(StudentProfileService profiles, ApplicationService applications) {
        this.profiles = profiles;
        this.applications = applications;
    }

    @GetMapping("/student/profile/cv")
    public ResponseEntity<byte[]> myCv() {
        return download(profiles.getMyCv());
    }

    @GetMapping("/recruiter/applications/{id}/cv")
    public ResponseEntity<byte[]> applicantCv(@PathVariable Long id) {
        return download(applications.getApplicantCv(id));
    }

    private ResponseEntity<byte[]> download(byte[] content) {
        // Use a fixed download name, never a path or filename supplied by an upload.
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=\"cv.pdf\"")
                .body(content);
    }
}
