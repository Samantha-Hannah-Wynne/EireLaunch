package com.example.eirelaunch.controller;

import com.example.eirelaunch.form.RegistrationForm;
import com.example.eirelaunch.form.StudentDetailsForm;
import com.example.eirelaunch.form.StudentProfileForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.service.AccountService;
import com.example.eirelaunch.service.ReviewService;
import com.example.eirelaunch.service.StudentProfileService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final AccountService accountService;
    private final StudentProfileService profiles;
    private final ReviewService reviews;
    private final Validator validator;

    public AccountController(AccountService accountService, StudentProfileService profiles,
                             ReviewService reviews, Validator validator) {
        this.accountService = accountService;
        this.profiles = profiles;
        this.reviews = reviews;
        this.validator = validator;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/account";
        }
        return "login";
    }

    @GetMapping("/register")
    public String showRegistration(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
                           BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        // Validate student profile fields only when signing up as a student
        if (form.getRole() == Role.STUDENT && form.getStudentDetails() != null) {
            for (ConstraintViolation<StudentDetailsForm> error : validator.validate(form.getStudentDetails())) {
                bindingResult.rejectValue("studentDetails." + error.getPropertyPath(),
                        "student.invalid", error.getMessage());
            }
        }
        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            accountService.register(form);
        } catch (IllegalArgumentException exception) {
            String field = exception.getMessage().contains("email") ? "email" : "cv";
            bindingResult.rejectValue(field, field + ".invalid", exception.getMessage());
            return "register";
        }

        redirectAttributes.addFlashAttribute("registrationSuccess", true);
        return "redirect:/register";
    }

    @GetMapping("/account")
    public String account(Model model) {
        AppUser user = accountService.getSignedInUser();
        model.addAttribute("fullName", user.getFullName());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("accountRole", user.getRole());
        if (user.getRole() == Role.STUDENT) {
            StudentProfileForm profile = profiles.getMyProfile();
            model.addAttribute("fullName", profile.getFullName());
        } else if (user.getRole() == Role.LECTURER) {
            model.addAttribute("pendingReviewCount", reviews.getPendingRequests().size());
        }
        return "account";
    }
}
