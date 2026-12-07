package com.example.eirelaunch.controller;

import com.example.eirelaunch.model.InternshipView;
import com.example.eirelaunch.service.InternshipService;
import com.example.eirelaunch.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
@RequestMapping("/internships")
public class InternshipController {

    private final InternshipService internshipService;
    private final ApplicationService applicationService;

    public InternshipController(InternshipService internshipService, ApplicationService applicationService) {
        this.internshipService = internshipService;
        this.applicationService = applicationService;
    }

    @GetMapping
    public String listInternships(@RequestParam(defaultValue = "") String keyword,
                                  @RequestParam(defaultValue = "") String location,
                                  Model model) {
        String searchKeyword = keyword.trim();
        String selectedLocation = location.trim();
        List<String> locations = internshipService.getLocations();
        validateFilters(searchKeyword, selectedLocation, locations);

        // The Model carries Java data to the HTML template.
        model.addAttribute("internships",
                internshipService.searchInternships(searchKeyword, selectedLocation));
        model.addAttribute("keyword", searchKeyword);
        model.addAttribute("location", selectedLocation);
        model.addAttribute("locations", locations);
        return "internships/list";
    }

    @GetMapping("/{id}")
    public String showInternship(@PathVariable Long id,
                                 @RequestParam(defaultValue = "") String keyword,
                                 @RequestParam(defaultValue = "") String location,
                                 Model model) {
        String searchKeyword = keyword.trim();
        String selectedLocation = location.trim();
        validateFilters(searchKeyword, selectedLocation, internshipService.getLocations());

        // Return a 404 response if the requested database record does not exist.
        InternshipView internship = internshipService.findInternshipById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        model.addAttribute("internship", internship);
        if (Boolean.TRUE.equals(model.getAttribute("studentSignedIn"))) {
            model.addAttribute("alreadyApplied", applicationService.hasApplied(id));
        }
        model.addAttribute("keyword", searchKeyword);
        model.addAttribute("location", selectedLocation);
        return "internships/details";
    }

    private void validateFilters(String keyword, String location, List<String> locations) {
        // Check typed URLs too, not just what the browser form allows.
        if (keyword.length() > 100 || location.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search filters are too long.");
        }

        if (!location.isEmpty() && !isValidLocation(location, locations)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a location from the list.");
        }
    }

    private boolean isValidLocation(String location, List<String> locations) {
        for (String item : locations) {
            if (item.equalsIgnoreCase(location)) {
                return true;
            }
        }
        return false;
    }
}
