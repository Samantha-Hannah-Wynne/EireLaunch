package com.example.eirelaunch;

import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.InternshipView;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-login-postings-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class LoginPostingTests {

    private static final String PASSWORD = "ExamplePassword!2026";
    private static String passwordHash;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository users;
    @Autowired
    private InternshipRepository internships;

    private AppUser owner;
    private AppUser other;
    private AppUser student;

    @BeforeAll
    static void createTestHash() {
        passwordHash = new BCryptPasswordEncoder().encode(PASSWORD);
    }

    @BeforeEach
    void prepareAccounts() {
        internships.deleteAll();
        users.deleteAll();
        owner = users.saveAndFlush(new AppUser("Owner Example", "owner@example.com",
                passwordHash, Role.RECRUITER));
        other = users.saveAndFlush(new AppUser("Other Example", "other@example.com",
                passwordHash, Role.RECRUITER));
        student = users.saveAndFlush(new AppUser("Student Example", "student@example.com",
                passwordHash, Role.STUDENT));
    }

    @Test
    void loginNormalisesEmailAndUsesTheStoredRole() throws Exception {
        MvcResult result = mvc.perform(post("/login").with(csrf())
                        .param("email", "  OWNER@EXAMPLE.COM  ").param("password", PASSWORD))
                .andExpect(redirectedUrl("/account"))
                .andExpect(authenticated().withUsername(owner.getEmail()).withRoles("RECRUITER"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);

        mvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("fullName", owner.getFullName()))
                .andExpect(content().string(not(containsString(passwordHash))));
        mvc.perform(get("/recruiter/postings").session(session)).andExpect(status().isOk());
    }

    @Test
    void studentCanLogInButCannotUseRecruiterTools() throws Exception {
        MvcResult result = mvc.perform(post("/login").with(csrf())
                        .param("email", student.getEmail()).param("password", PASSWORD))
                .andExpect(redirectedUrl("/account"))
                .andExpect(authenticated().withRoles("STUDENT")).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/recruiter/postings").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidatesTheSessionAndDeletesItsCookie() throws Exception {
        MvcResult login = mvc.perform(post("/login").with(csrf())
                        .param("email", owner.getEmail()).param("password", PASSWORD))
                .andExpect(authenticated()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0)).andExpect(unauthenticated());
    }

    @Test
    void createUsesTheSignedInOwnerAndStartsOpenAndPrivate() throws Exception {
        mvc.perform(validForm("/recruiter/postings")
                        .param("recruiterId", other.getId().toString()).param("closed", "true"))
                .andExpect(redirectedUrl("/recruiter/postings"));
        Internship saved = internships.findAll().get(0);
        assertThat(saved.getRecruiter().getId()).isEqualTo(owner.getId());
        assertThat(saved.isClosed()).isFalse();
        assertThat(saved.isShowRecruiter()).isFalse();
    }

    @Test
    void invalidPostingInputsAreShownWithoutSaving() throws Exception {
        mvc.perform(post("/recruiter/postings").with(csrf())
                        .with(user(owner.getEmail()).roles("RECRUITER")).param("title", " "))
                .andExpect(status().isOk()).andExpect(view().name("recruiter/posting-form"))
                .andExpect(model().attributeHasFieldErrors("postingForm", "title", "company",
                        "location", "duration", "description"));
        assertThat(internships.count()).isZero();
    }

    @Test
    void otherRecruiterCannotReadPrivateFormsOrChangeAnyOwnedPosting() throws Exception {
        Internship posting = savedPosting(owner, "Owner posting");
        String base = "/recruiter/postings/" + posting.getId();
        for (String action : List.of("edit", "delete")) {
            mvc.perform(get(base + "/" + action).with(user(other.getEmail()).roles("RECRUITER")))
                    .andExpect(status().isForbidden());
        }
        for (String action : List.of("edit", "close", "reopen", "delete")) {
            mvc.perform(validForm(base + "/" + action).with(user(other.getEmail()).roles("RECRUITER")))
                    .andExpect(status().isForbidden());
        }
        assertThat(internships.findById(posting.getId()).orElseThrow().getTitle()).isEqualTo("Owner posting");
    }

    @Test
    void ownerCanEditCloseReopenAndDeletePosting() throws Exception {
        Internship posting = savedPosting(owner, "First posting");
        mvc.perform(validForm("/recruiter/postings/" + posting.getId() + "/edit")
                        .param("showRecruiter", "true"))
                .andExpect(redirectedUrl("/recruiter/postings"));

        MvcResult details = mvc.perform(get("/internships/{id}", posting.getId()))
                .andExpect(content().string(containsString(owner.getFullName()))).andReturn();
        InternshipView view = (InternshipView) details.getModelAndView().getModel().get("internship");
        assertThat(view.getRecruiterEmail()).isEqualTo(owner.getEmail());

        mvc.perform(post("/recruiter/postings/{id}/close", posting.getId()).with(csrf())
                        .with(user(owner.getEmail()).roles("RECRUITER")))
                .andExpect(redirectedUrl("/recruiter/postings"));
        mvc.perform(get("/internships")).andExpect(model().attribute("internships", hasSize(0)));

        mvc.perform(post("/recruiter/postings/{id}/reopen", posting.getId()).with(csrf())
                        .with(user(owner.getEmail()).roles("RECRUITER")))
                .andExpect(redirectedUrl("/recruiter/postings"));
        mvc.perform(get("/internships")).andExpect(model().attribute("internships", hasSize(1)));

        mvc.perform(post("/recruiter/postings/{id}/delete", posting.getId()).with(csrf())
                        .with(user(owner.getEmail()).roles("RECRUITER")))
                .andExpect(redirectedUrl("/recruiter/postings"));
        mvc.perform(get("/internships/{id}", posting.getId())).andExpect(status().isNotFound());
    }

    private Internship savedPosting(AppUser recruiter, String title) {
        Internship posting = new Internship(title, "Demo Company", "Dublin", "12 weeks", "Learn Java.");
        posting.setRecruiter(recruiter);
        return internships.saveAndFlush(posting);
    }

    private MockHttpServletRequestBuilder validForm(String path) {
        return post(path).with(csrf()).with(user(owner.getEmail()).roles("RECRUITER"))
                .param("title", "Web Internship").param("company", "Demo Company")
                .param("location", "Dublin").param("duration", "12 weeks")
                .param("description", "Learn Java.");
    }
}
