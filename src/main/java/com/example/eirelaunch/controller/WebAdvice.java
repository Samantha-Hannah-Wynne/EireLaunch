package com.example.eirelaunch.controller;

import com.example.eirelaunch.service.ApplicationActionException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

// Supplies shared navbar attributes on every page and handles custom error pages
@ControllerAdvice
public class WebAdvice {

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("signedIn")
    public boolean signedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @ModelAttribute("recruiterSignedIn")
    public boolean recruiterSignedIn(Authentication authentication) {
        return hasRole(authentication, "ROLE_RECRUITER");
    }

    @ModelAttribute("studentSignedIn")
    public boolean studentSignedIn(Authentication authentication) {
        return hasRole(authentication, "ROLE_STUDENT");
    }

    @ModelAttribute("lecturerSignedIn")
    public boolean lecturerSignedIn(Authentication authentication) {
        return hasRole(authentication, "ROLE_LECTURER");
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (!signedIn(authentication)) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority.getAuthority().equals(role)) {
                return true;
            }
        }
        return false;
    }

    @ExceptionHandler(ApplicationActionException.class)
    public String applicationAction(ApplicationActionException exception, Model model,
                                    HttpServletResponse response, Authentication authentication) {
        addNavigation(model, authentication);
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        model.addAttribute("actionMessage", exception.getMessage());
        return "error/action";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String oversizedUpload(HttpServletResponse response, Model model, Authentication authentication) {
        addNavigation(model, authentication);
        response.setStatus(413);
        return "error/413";
    }

    private void addNavigation(Model model, Authentication authentication) {
        // Spring clears the original page model when it handles an exception.
        model.addAttribute("signedIn", signedIn(authentication));
        model.addAttribute("studentSignedIn", studentSignedIn(authentication));
        model.addAttribute("recruiterSignedIn", recruiterSignedIn(authentication));
        model.addAttribute("lecturerSignedIn", lecturerSignedIn(authentication));
        model.addAttribute("currentPath", "");
    }
}
