package com.example.eirelaunch.controller;

import com.example.eirelaunch.form.StudentProfileForm;
import com.example.eirelaunch.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class StudentProfileController {

    private final StudentProfileService profiles;

    public StudentProfileController(StudentProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/student/profile")
    public String profile(Model model) {
        model.addAttribute("profileForm", profiles.getMyProfile());
        model.addAttribute("hasCv", profiles.hasCv());
        return "student/profile";
    }

    @PostMapping("/student/profile")
    public String save(@Valid @ModelAttribute("profileForm") StudentProfileForm form,
                       BindingResult errors, Model model, RedirectAttributes redirect) {
        model.addAttribute("hasCv", profiles.hasCv());
        if (errors.hasErrors()) {
            return "student/profile";
        }
        try {
            profiles.updateMyProfile(form);
        } catch (IllegalArgumentException exception) {
            errors.rejectValue("cv", "cv.invalid", exception.getMessage());
            return "student/profile";
        }
        redirect.addFlashAttribute("profileSaved", true);
        return "redirect:/student/profile";
    }
}
