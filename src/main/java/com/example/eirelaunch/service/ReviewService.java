package com.example.eirelaunch.service;

import com.example.eirelaunch.form.ReviewSubmissionForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.ProfessorReview;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.ProfessorReviewRepository;
import com.example.eirelaunch.repository.StudentProfileRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);
    private static final int MAX_REVIEW_WORDS = 200;

    private final AccountService accountService;
    private final UserRepository userRepository;
    private final ProfessorReviewRepository reviewRepository;
    private final StudentProfileRepository profileRepository;

    public ReviewService(AccountService accountService, UserRepository userRepository,
                         ProfessorReviewRepository reviewRepository,
                         StudentProfileRepository profileRepository) {
        this.accountService = accountService;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.profileRepository = profileRepository;
    }

    public void requestReview(String lecturerEmail) {
        AppUser student = currentUser(Role.STUDENT);
        String cleanedEmail = lecturerEmail == null ? "" : lecturerEmail.trim();
        if (cleanedEmail.isEmpty()) {
            throw new IllegalArgumentException("Enter your lecturer's college email address.");
        }

        AppUser lecturer = userRepository.findByEmailIgnoreCase(cleanedEmail).orElse(null);
        if (lecturer == null || lecturer.getRole() != Role.LECTURER) {
            throw new IllegalArgumentException("No lecturer account was found with that college email address.");
        }

        if (reviewRepository.existsByStudentIdAndLecturerId(student.getId(), lecturer.getId())) {
            throw new IllegalArgumentException("You have already requested a review from this lecturer.");
        }

        ProfessorReview saved = reviewRepository.save(new ProfessorReview(student, lecturer));
        log.info("Student {} requested academic review {} from lecturer {}",
                student.getId(), saved.getId(), lecturer.getId());
    }

    @Transactional(readOnly = true)
    public List<ProfessorReview> getMyStudentReviews() {
        AppUser student = currentUser(Role.STUDENT);
        return reviewRepository.findByStudentIdOrderByRequestedAtDesc(student.getId());
    }

    @Transactional(readOnly = true)
    public Double getMyAverageRating() {
        AppUser student = currentUser(Role.STUDENT);
        return getAverageRatingForStudent(student.getId());
    }

    @Transactional(readOnly = true)
    public List<ProfessorReview> getPendingRequests() {
        AppUser lecturer = currentUser(Role.LECTURER);
        return reviewRepository.findByLecturerIdAndRatingIsNullOrderByRequestedAtDesc(lecturer.getId());
    }

    @Transactional(readOnly = true)
    public List<ProfessorReview> getSubmittedReviews() {
        AppUser lecturer = currentUser(Role.LECTURER);
        return reviewRepository.findByLecturerIdAndRatingIsNotNullOrderByReviewedAtDesc(lecturer.getId());
    }

    @Transactional(readOnly = true)
    public ProfessorReview getOwnedPendingRequest(Long reviewId) {
        AppUser lecturer = currentUser(Role.LECTURER);
        ProfessorReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review request not found."));

        if (!review.getLecturer().getId().equals(lecturer.getId())) {
            throw new AccessDeniedException("You can only respond to review requests sent to your account.");
        }
        if (review.isCompleted()) {
            throw new ApplicationActionException("You have already submitted a review for this student.");
        }
        return review;
    }

    @Transactional(readOnly = true)
    public StudentProfile getStudentProfileForRequest(Long reviewId) {
        ProfessorReview review = getOwnedPendingRequest(reviewId);
        return profileRepository.findById(review.getStudent().getId()).orElse(null);
    }

    public void submitReview(Long reviewId, ReviewSubmissionForm form) {
        ProfessorReview review = getOwnedPendingRequest(reviewId);

        if (countWords(form.getComment()) > MAX_REVIEW_WORDS) {
            throw new IllegalArgumentException("Keep your review to 200 words or fewer.");
        }

        review.complete(form.getRating(), form.getComment());
        reviewRepository.save(review);
        log.info("Lecturer {} submitted {}-star review {}", review.getLecturer().getId(), form.getRating(), reviewId);
    }

    @Transactional(readOnly = true)
    public List<ProfessorReview> getCompletedReviewsForStudent(Long studentId) {
        return reviewRepository.findByStudentIdAndRatingIsNotNullOrderByReviewedAtDesc(studentId);
    }

    // Add up all star ratings for this student and round to one decimal place.
    @Transactional(readOnly = true)
    public Double getAverageRatingForStudent(Long studentId) {
        List<ProfessorReview> completed = getCompletedReviewsForStudent(studentId);
        if (completed.isEmpty()) {
            return null;
        }
        int totalStars = 0;
        for (ProfessorReview review : completed) {
            totalStars += review.getRating();
        }
        return Math.round((totalStars * 10.0) / completed.size()) / 10.0;
    }

    private int countWords(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return text.trim().split("\\s+").length;
    }

    private AppUser currentUser(Role role) {
        AppUser user = accountService.getSignedInUser();
        if (user.getRole() != role) {
            throw new AccessDeniedException("This action requires a " + role + " account.");
        }
        return user;
    }
}
