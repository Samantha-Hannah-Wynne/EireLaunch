package com.example.eirelaunch.service;

import com.example.eirelaunch.form.PostingForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.InternshipView;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.JobApplicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Handles both public internship browsing and recruiter posting management.
@Service
@Transactional
public class InternshipService {

    private static final Logger log = LoggerFactory.getLogger(InternshipService.class);

    private final InternshipRepository internshipRepository;
    private final AccountService accountService;
    private final JobApplicationRepository applicationRepository;

    public InternshipService(InternshipRepository internshipRepository,
                             AccountService accountService,
                             JobApplicationRepository applicationRepository) {
        this.internshipRepository = internshipRepository;
        this.accountService = accountService;
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public List<InternshipView> searchInternships(String keyword, String location) {
        List<InternshipView> results = new ArrayList<>();
        for (Internship internship : internshipRepository.searchInternships(keyword, location)) {
            results.add(new InternshipView(internship));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<String> getLocations() {
        return internshipRepository.findLocations();
    }

    @Transactional(readOnly = true)
    public Optional<InternshipView> findInternshipById(Long id) {
        Optional<Internship> internship = internshipRepository.findById(id);
        if (internship.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new InternshipView(internship.get()));
    }

    @Transactional(readOnly = true)
    public List<InternshipView> getMyPostings() {
        AppUser recruiter = currentRecruiter();
        List<InternshipView> results = new ArrayList<>();
        for (Internship internship : internshipRepository.findByRecruiterIdOrderByIdDesc(recruiter.getId())) {
            results.add(new InternshipView(internship));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public PostingForm getPostingForm(Long id) {
        return new PostingForm(ownedPosting(id));
    }

    @Transactional(readOnly = true)
    public InternshipView getOwnedPosting(Long id) {
        return new InternshipView(ownedPosting(id));
    }

    @Transactional(readOnly = true)
    public boolean hasApplications(Long id) {
        ownedPosting(id);
        return applicationRepository.existsByInternshipId(id);
    }

    public void createPosting(PostingForm form) {
        AppUser recruiter = currentRecruiter();
        Internship internship = new Internship(
                form.getTitle(), form.getCompany(), form.getLocation(),
                form.getDuration(), form.getDescription());
        internship.setRecruiter(recruiter);
        internship.setShowRecruiter(form.isShowRecruiter());
        internshipRepository.save(internship);
        log.info("Recruiter {} created posting {}", recruiter.getId(), internship.getId());
    }

    public void updatePosting(Long id, PostingForm form) {
        Internship internship = ownedPosting(id);
        internship.setTitle(form.getTitle());
        internship.setCompany(form.getCompany());
        internship.setLocation(form.getLocation());
        internship.setDuration(form.getDuration());
        internship.setDescription(form.getDescription());
        internship.setShowRecruiter(form.isShowRecruiter());
        internshipRepository.save(internship);
        log.info("Updated posting {}", id);
    }

    public void closePosting(Long id) {
        Internship internship = ownedPosting(id);
        internship.setClosed(true);
        internshipRepository.save(internship);
        log.info("Closed posting {}", id);
    }

    public void reopenPosting(Long id) {
        Internship internship = ownedPosting(id);
        internship.setClosed(false);
        internshipRepository.save(internship);
        log.info("Reopened posting {}", id);
    }

    public void deletePosting(Long id) {
        Internship internship = ownedPosting(id);
        if (applicationRepository.existsByInternshipId(id)) {
            throw new ApplicationActionException(
                    "This posting has applications and cannot be deleted. Close it instead to keep the application history.");
        }
        internshipRepository.delete(internship);
        log.info("Deleted posting {}", id);
    }

    private AppUser currentRecruiter() {
        AppUser user = accountService.getSignedInUser();
        if (user.getRole() != Role.RECRUITER) {
            throw new AccessDeniedException("A recruiter account is required.");
        }
        return user;
    }

    private Internship ownedPosting(Long id) {
        AppUser recruiter = currentRecruiter();
        Internship internship = internshipRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Posting not found."));
        // A recruiter role alone is not enough: the posting must belong to this account.
        if (internship.getRecruiter() == null
                || !internship.getRecruiter().getId().equals(recruiter.getId())) {
            throw new AccessDeniedException("You can only manage your own postings.");
        }
        return internship;
    }
}
