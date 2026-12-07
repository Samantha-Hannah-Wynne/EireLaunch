package com.example.eirelaunch.controller;

import com.example.eirelaunch.form.ReviewSubmissionForm;
import com.example.eirelaunch.model.ProfessorReview;
import com.example.eirelaunch.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping("/student/reviews")
    public String studentReviews(Model model) {
        model.addAttribute("reviews", reviews.getMyStudentReviews());
        model.addAttribute("averageRating", reviews.getMyAverageRating());
        if (!model.containsAttribute("lecturerEmail")) {
            model.addAttribute("lecturerEmail", "");
        }
        return "student/reviews";
    }

    @PostMapping("/student/reviews")
    public String requestReview(@RequestParam(defaultValue = "") String lecturerEmail,
                                Model model, RedirectAttributes redirect) {
        try {
            reviews.requestReview(lecturerEmail);
        } catch (IllegalArgumentException exception) {
            model.addAttribute("reviews", reviews.getMyStudentReviews());
            model.addAttribute("averageRating", reviews.getMyAverageRating());
            model.addAttribute("lecturerEmail", lecturerEmail.strip());
            model.addAttribute("emailError", exception.getMessage());
            return "student/reviews";
        }

        redirect.addFlashAttribute("requestSent", true);
        return "redirect:/student/reviews";
    }

    @GetMapping("/lecturer/reviews")
    public String lecturerReviews(Model model) {
        model.addAttribute("pendingRequests", reviews.getPendingRequests());
        model.addAttribute("submittedReviews", reviews.getSubmittedReviews());
        return "lecturer/reviews";
    }

    @GetMapping("/lecturer/reviews/{id}")
    public String showReviewForm(@PathVariable Long id, Model model) {
        ProfessorReview request = reviews.getOwnedPendingRequest(id);
        model.addAttribute("reviewRequest", request);
        model.addAttribute("studentProfile", reviews.getStudentProfileForRequest(id));
        model.addAttribute("reviewForm", new ReviewSubmissionForm());
        return "lecturer/review-form";
    }

    @PostMapping("/lecturer/reviews/{id}")
    public String submitReview(@PathVariable Long id,
                               @Valid @ModelAttribute("reviewForm") ReviewSubmissionForm form,
                               BindingResult bindingResult, Model model,
                               RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("reviewRequest", reviews.getOwnedPendingRequest(id));
            model.addAttribute("studentProfile", reviews.getStudentProfileForRequest(id));
            return "lecturer/review-form";
        }

        try {
            reviews.submitReview(id, form);
        } catch (IllegalArgumentException exception) {
            bindingResult.rejectValue("comment", "comment.tooLong", exception.getMessage());
            model.addAttribute("reviewRequest", reviews.getOwnedPendingRequest(id));
            model.addAttribute("studentProfile", reviews.getStudentProfileForRequest(id));
            return "lecturer/review-form";
        }

        redirect.addFlashAttribute("reviewSaved", true);
        return "redirect:/lecturer/reviews";
    }
}
