package com.example.eirelaunch;

import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.repository.StudentProfileRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-registration-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class RegistrationTests {

    private static final String PASSWORD = "ExamplePassword!2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private StudentProfileRepository profiles;

    @BeforeEach
    void clearTestAccounts() {
        profiles.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registrationPageIsPublicAndIncludesACsrfToken() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("Use at least 12 characters.")))
                .andExpect(unauthenticated());
    }

    @Test
    void studentRegistrationStoresAHashAndDoesNotSignIn() throws Exception {
        MvcResult result = mockMvc.perform(registration(
                        "  Student@Example.com  ", PASSWORD, "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attribute("registrationSuccess", true))
                .andExpect(unauthenticated())
                .andReturn();

        AppUser user = userRepository.findByEmailIgnoreCase("student@example.com").orElseThrow();
        assertThat(userRepository.count()).isEqualTo(1);
        assertThat(user.getFullName()).isEqualTo("Test Person");
        assertThat(user.getEmail()).isEqualTo("student@example.com");
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2a$");
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();

        mockMvc.perform(get("/register").flashAttrs(result.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Account created")))
                .andExpect(content().string(not(containsString(PASSWORD))))
                .andExpect(unauthenticated());
    }

    @Test
    void recruiterCanRegister() throws Exception {
        mockMvc.perform(registration("recruiter@example.com", PASSWORD, "RECRUITER"))
                .andExpect(status().is3xxRedirection());

        assertThat(userRepository.findByEmailIgnoreCase("recruiter@example.com")
                .orElseThrow().getRole()).isEqualTo(Role.RECRUITER);
    }

    @Test
    void emptyFieldsShowErrorsWithoutSavingAnAccount() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", " ").param("email", " ")
                        .param("password", " ").param("role", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors(
                        "registrationForm", "fullName", "email", "password", "role"));

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void duplicateEmailShowsAFieldErrorWithoutChangingTheOriginalAccount() throws Exception {
        mockMvc.perform(registration("student@example.com", PASSWORD, "STUDENT"))
                .andExpect(status().is3xxRedirection());
        String originalHash = userRepository.findByEmailIgnoreCase("student@example.com")
                .orElseThrow().getPasswordHash();

        mockMvc.perform(registration("  STUDENT@EXAMPLE.COM  ", "AnotherPassword!2026", "RECRUITER"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "email"))
                .andExpect(content().string(containsString("An account already uses this email address.")))
                .andExpect(content().string(not(containsString("AnotherPassword!2026"))));

        AppUser original = userRepository.findByEmailIgnoreCase("student@example.com").orElseThrow();
        assertThat(userRepository.count()).isEqualTo(1);
        assertThat(original.getRole()).isEqualTo(Role.STUDENT);
        assertThat(original.getPasswordHash()).isEqualTo(originalHash);
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        mockMvc.perform(registration("student@example.com", "short", "STUDENT"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "password"));

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void missingCsrfTokenIsBlocked() throws Exception {
        mockMvc.perform(post("/register"))
                .andExpect(status().isForbidden());

        assertThat(userRepository.count()).isZero();
    }

    private MockMultipartHttpServletRequestBuilder registration(String email, String password, String role) {
        return multipart("/register").file(TestCv.file("Registration CV")).with(csrf())
                .param("fullName", "  Test Person  ")
                .param("email", email)
                .param("password", password)
                .param("role", role)
                .param("studentDetails.phone", "+353 871234567")
                .param("studentDetails.location", "Dublin")
                .param("studentDetails.college", "Example College")
                .param("studentDetails.course", "Computing")
                .param("studentDetails.graduationYear", "2028");
    }
}
