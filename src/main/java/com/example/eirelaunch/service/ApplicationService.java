package com.example.eirelaunch.service;

import com.example.eirelaunch.form.StudentProfileForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.JobApplication;
import com.example.eirelaunch.model.JobApplicationView;
import com.example.eirelaunch.model.ProfessorReview;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.JobApplicationRepository;
import com.example.eirelaunch.repository.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);
    private final AccountService accounts;
    private final InternshipService internships;
    private final InternshipRepository internshipRepository;
    private final JobApplicationRepository applications;
    private final StudentProfileRepository profiles;
    private final ReviewService reviews;

    public ApplicationService(AccountService accounts, InternshipService internships,
                              InternshipRepository internshipRepository,
                              JobApplicationRepository applications,
                              StudentProfileRepository profiles,
                              ReviewService reviews) {
        this.accounts = accounts;
        this.internships = internships;
        this.internshipRepository = internshipRepository;
        this.applications = applications;
        this.profiles = profiles;
        this.reviews = reviews;
    }

    public void apply(Long internshipId) {
        AppUser student = currentUser(Role.STUDENT);
        Internship internship = internshipRepository.findById(internshipId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Posting not found."));

        if (internship.isClosed()) {
            throw new ApplicationActionException("This posting is closed and no longer accepts applications.");
        }
        if (applications.existsByStudentIdAndInternshipId(student.getId(), internshipId)) {
            throw new ApplicationActionException("You have already applied to this posting. You can find it in My applications.");
        }
        if (!profiles.existsById(student.getId())) {
            throw new ApplicationActionException("Complete your student profile and upload a CV before applying.");
        }

        // Store the relationship, not a copy: recruiters see the student's latest details and CV.
        JobApplication application = applications.save(new JobApplication(student, internship));
        log.info("Student {} submitted application {} for posting {}", student.getId(), application.getId(), internshipId);
    }

    @Transactional(readOnly = true)
    public boolean hasApplied(Long internshipId) {
        return applications.existsByStudentIdAndInternshipId(currentUser(Role.STUDENT).getId(), internshipId);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationView> getMyApplications() {
        AppUser student = currentUser(Role.STUDENT);
        List<JobApplicationView> results = new ArrayList<>();
        for (JobApplication application : applications.findByStudentIdOrderByAppliedAtDesc(student.getId())) {
            results.add(toView(application));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<JobApplicationView> getApplicants(Long internshipId) {
        internships.getOwnedPosting(internshipId);
        List<JobApplicationView> results = new ArrayList<>();
        for (JobApplication application : applications.findByInternshipIdOrderByAppliedAtDesc(internshipId)) {
            results.add(toView(application));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public StudentProfileForm getApplicantProfile(Long applicationId) {
        return new StudentProfileForm(applicantProfile(ownedApplication(applicationId)));
    }

    @Transactional(readOnly = true)
    public JobApplicationView getApplicantSummary(Long applicationId) {
        return toView(ownedApplication(applicationId));
    }

    @Transactional(readOnly = true)
    public List<ProfessorReview> getApplicantReviews(Long applicationId) {
        JobApplication application = ownedApplication(applicationId);
        return reviews.getCompletedReviewsForStudent(application.getStudent().getId());
    }

    private JobApplicationView toView(JobApplication application) {
        Long studentId = application.getStudent().getId();
        List<ProfessorReview> completedReviews = reviews.getCompletedReviewsForStudent(studentId);
        Double averageRating = reviews.getAverageRatingForStudent(studentId);
        return new JobApplicationView(application, applicantProfile(application),
                averageRating, completedReviews.size());
    }

    @Transactional(readOnly = true)
    public byte[] getApplicantCv(Long applicationId) {
        JobApplication application = ownedApplication(applicationId);
        return applicantProfile(application).getCvContent();
    }

    private JobApplication ownedApplication(Long applicationId) {
        AppUser recruiter = currentUser(Role.RECRUITER);
        JobApplication application = applications.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        AppUser owner = application.getInternship().getRecruiter();
        if (owner == null || !owner.getId().equals(recruiter.getId())) {
            throw new AccessDeniedException("You can only view applicants to your own postings.");
        }
        return application;
    }

    private StudentProfile applicantProfile(JobApplication application) {
        return profiles.findById(application.getStudent().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found."));
    }

    private AppUser currentUser(Role role) {
        AppUser user = accounts.getSignedInUser();
        if (user.getRole() != role) {
            throw new AccessDeniedException("This action requires a " + role + " account.");
        }
        return user;
    }
}
