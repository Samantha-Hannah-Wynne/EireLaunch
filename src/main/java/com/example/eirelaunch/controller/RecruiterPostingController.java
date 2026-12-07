package com.example.eirelaunch.controller;

import com.example.eirelaunch.form.PostingForm;
import com.example.eirelaunch.service.InternshipService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/recruiter/postings")
public class RecruiterPostingController {

    private final InternshipService internships;

    public RecruiterPostingController(InternshipService internships) {
        this.internships = internships;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("postings", internships.getMyPostings());
        return "recruiter/postings";
    }

    @GetMapping("/new")
    public String newPosting(Model model) {
        model.addAttribute("postingForm", new PostingForm());
        model.addAttribute("editing", false);
        return "recruiter/posting-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("postingForm") PostingForm form,
                         BindingResult bindingResult, Model model,
                         RedirectAttributes redirectAttributes) {
        model.addAttribute("editing", false);
        if (bindingResult.hasErrors()) {
            return "recruiter/posting-form";
        }
        internships.createPosting(form);
        redirectAttributes.addFlashAttribute("postingMessage", "Posting created.");
        return "redirect:/recruiter/postings";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("postingForm", internships.getPostingForm(id));
        model.addAttribute("editing", true);
        model.addAttribute("postingId", id);
        return "recruiter/posting-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("postingForm") PostingForm form,
                         BindingResult bindingResult, Model model,
                         RedirectAttributes redirectAttributes) {
        // Check ownership even if the submitted fields are invalid.
        internships.getPostingForm(id);
        model.addAttribute("editing", true);
        model.addAttribute("postingId", id);
        if (bindingResult.hasErrors()) {
            return "recruiter/posting-form";
        }
        internships.updatePosting(id, form);
        redirectAttributes.addFlashAttribute("postingMessage", "Posting updated.");
        return "redirect:/recruiter/postings";
    }

    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        internships.closePosting(id);
        redirectAttributes.addFlashAttribute("postingMessage", "Posting closed.");
        return "redirect:/recruiter/postings";
    }

    @PostMapping("/{id}/reopen")
    public String reopen(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        internships.reopenPosting(id);
        redirectAttributes.addFlashAttribute("postingMessage", "Posting reopened.");
        return "redirect:/recruiter/postings";
    }

    @GetMapping("/{id}/delete")
    public String confirmDelete(@PathVariable Long id, Model model) {
        model.addAttribute("posting", internships.getOwnedPosting(id));
        model.addAttribute("hasApplications", internships.hasApplications(id));
        return "recruiter/delete";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        internships.deletePosting(id);
        redirectAttributes.addFlashAttribute("postingMessage", "Posting deleted.");
        return "redirect:/recruiter/postings";
    }
}
