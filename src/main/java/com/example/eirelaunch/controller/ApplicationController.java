package com.example.eirelaunch.controller;

import com.example.eirelaunch.service.ApplicationService;
import com.example.eirelaunch.service.InternshipService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ApplicationController {

    private final ApplicationService applications;
    private final InternshipService internships;

    public ApplicationController(ApplicationService applications, InternshipService internships) {
        this.applications = applications;
        this.internships = internships;
    }

    @PostMapping("/student/applications/{internshipId}")
    public String apply(@PathVariable Long internshipId, RedirectAttributes redirect) {
        applications.apply(internshipId);
        redirect.addFlashAttribute("applicationSent", true);
        return "redirect:/internships/" + internshipId;
    }

    @GetMapping("/student/applications")
    public String myApplications(Model model) {
        model.addAttribute("applications", applications.getMyApplications());
        return "student/applications";
    }

    @GetMapping("/recruiter/postings/{id}/applicants")
    public String applicants(@PathVariable Long id, Model model) {
        model.addAttribute("posting", internships.getOwnedPosting(id));
        model.addAttribute("applications", applications.getApplicants(id));
        return "recruiter/applicants";
    }

    @GetMapping("/recruiter/applications/{id}")
    public String applicant(@PathVariable Long id, Model model) {
        model.addAttribute("jobApplication", applications.getApplicantSummary(id));
        model.addAttribute("profile", applications.getApplicantProfile(id));
        model.addAttribute("reviews", applications.getApplicantReviews(id));
        return "recruiter/applicant";
    }
}
