package com.example.eirelaunch.service;

import com.example.eirelaunch.form.RegistrationForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.StudentProfileRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AccountService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    // Recognised Irish university and college domains for lecturer verification.
    private static final List<String> IRISH_COLLEGE_DOMAINS = List.of(
            "tcd.ie", "ucd.ie", "ucc.ie", "universityofgalway.ie", "nuigalway.ie",
            "dcu.ie", "ul.ie", "mu.ie", "nuim.ie", "tudublin.ie", "mtu.ie",
            "atu.ie", "setu.ie", "tus.ie", "dkit.ie", "iadt.ie", "ncirl.ie",
            "rcsi.ie", "griffith.ie", "dbs.ie", "cct.ie", "hiberniacollege.net"
    );

    private final UserRepository userRepository;
    private final StudentProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final CvService cvService;

    public AccountService(UserRepository userRepository, StudentProfileRepository profileRepository,
                          PasswordEncoder passwordEncoder, CvService cvService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.cvService = cvService;
    }

    public AppUser register(RegistrationForm form) {
        if (userRepository.existsByEmailIgnoreCase(form.getEmail())) {
            log.info("Registration rejected: email already in use");
            throw new IllegalArgumentException("An account already uses this email address.");
        }

        if (form.getRole() == Role.LECTURER && !isCollegeEmail(form.getEmail())) {
            throw new IllegalArgumentException(
                    "Lecturers must register with an official college or university email address (for example @tcd.ie, @ucd.ie, @tudublin.ie, @ncirl.ie or .edu).");
        }

        byte[] cv = null;
        if (form.getRole() == Role.STUDENT) {
            cv = cvService.validateAndRead(form.getCv());
        }

        // Only the hash goes into AppUser, never the original password.
        AppUser savedUser = userRepository.save(new AppUser(
                form.getFullName(),
                form.getEmail(),
                passwordEncoder.encode(form.getPassword()),
                form.getRole()));

        if (savedUser.getRole() == Role.STUDENT) {
            profileRepository.save(new StudentProfile(
                    savedUser,
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    form.getStudentDetails(),
                    cv));
        }

        log.info("Created {} account with ID {}", savedUser.getRole(), savedUser.getId());
        return savedUser;
    }

    @Transactional(readOnly = true)
    public AppUser getSignedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Sign in to use your account.");
        }

        // Use the signed-in identity, not an account ID supplied by the browser.
        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Account not found."));
    }

    // Spring Security calls this method automatically when someone submits the login form.
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        AppUser user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));

        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .build();
    }

    // Check that a lecturer email belongs to a recognised Irish college, .edu or .ac.uk domain.
    private boolean isCollegeEmail(String email) {
        int atIndex = email == null ? -1 : email.lastIndexOf('@');
        if (atIndex < 0 || atIndex == email.length() - 1) {
            return false;
        }
        String domain = email.substring(atIndex + 1).toLowerCase();
        if (domain.endsWith(".edu") || domain.endsWith(".ac.uk") || domain.endsWith(".ac.ie")) {
            return true;
        }
        for (String collegeDomain : IRISH_COLLEGE_DOMAINS) {
            if (domain.equals(collegeDomain) || domain.endsWith("." + collegeDomain)) {
                return true;
            }
        }
        return false;
    }
}
