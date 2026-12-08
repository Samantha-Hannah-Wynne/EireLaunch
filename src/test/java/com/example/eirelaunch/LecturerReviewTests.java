package com.example.eirelaunch;

import com.example.eirelaunch.form.StudentDetailsForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.JobApplication;
import com.example.eirelaunch.model.ProfessorReview;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.JobApplicationRepository;
import com.example.eirelaunch.repository.ProfessorReviewRepository;
import com.example.eirelaunch.repository.StudentProfileRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-lecturer-reviews-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class LecturerReviewTests {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private StudentProfileRepository profiles;
    @Autowired private InternshipRepository internships;
    @Autowired private JobApplicationRepository applications;
    @Autowired private ProfessorReviewRepository reviews;

    private AppUser student;
    private AppUser lecturerOne;
    private AppUser lecturerTwo;
    private AppUser recruiter;
    private Internship posting;

    @BeforeEach
    void setUp() {
        reviews.deleteAll();
        applications.deleteAll();
        profiles.deleteAll();
        internships.deleteAll();
        users.deleteAll();

        student = users.saveAndFlush(new AppUser("Aoife Byrne", "aoife@example.com", "test-hash", Role.STUDENT));
        profiles.saveAndFlush(new StudentProfile(student, student.getFullName(),
                student.getEmail(), details(), TestCv.pdf("Aoife CV")));

        lecturerOne = users.saveAndFlush(new AppUser("Dr. Siobhán Murphy", "s.murphy@tcd.ie", "test-hash", Role.LECTURER));
        lecturerTwo = users.saveAndFlush(new AppUser("Prof. Liam Kelly", "l.kelly@ucd.ie", "test-hash", Role.LECTURER));
        recruiter = users.saveAndFlush(new AppUser("Hiring Manager", "hr@company.ie", "test-hash", Role.RECRUITER));

        posting = new Internship("Backend Java Intern", "Dublin Tech", "Dublin", "12 weeks", "Spring Boot internship.");
        posting.setRecruiter(recruiter);
        posting = internships.saveAndFlush(posting);
    }

    @Test
    void lecturerRegistrationRequiresOfficialCollegeEmailDomain() throws Exception {
        mvc.perform(multipart("/register").with(csrf())
                        .param("fullName", "Fake Lecturer")
                        .param("email", "not-a-college@gmail.com")
                        .param("password", "ExamplePassword!2026")
                        .param("role", "LECTURER"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "email"))
                .andExpect(content().string(containsString("official college or university email")));
        assertThat(users.findByEmailIgnoreCase("not-a-college@gmail.com")).isEmpty();

        mvc.perform(multipart("/register").with(csrf())
                        .param("fullName", "Dr. Niamh Doyle")
                        .param("email", "niamh.doyle@tudublin.ie")
                        .param("password", "ExamplePassword!2026")
                        .param("role", "LECTURER"))
                .andExpect(redirectedUrl("/register"));
        assertThat(users.findByEmailIgnoreCase("niamh.doyle@tudublin.ie")
                .orElseThrow().getRole()).isEqualTo(Role.LECTURER);
    }

    @Test
    void studentRequestAppearsOnLecturerAccountAndHiringManagerSeesOverallRating() throws Exception {
        // 1. Student requests reviews from two registered professors using their college emails.
        mvc.perform(post("/student/reviews").with(csrf())
                        .with(user(student.getEmail()).roles("STUDENT"))
                        .param("lecturerEmail", "  S.MURPHY@TCD.IE  "))
                .andExpect(redirectedUrl("/student/reviews"));

        mvc.perform(post("/student/reviews").with(csrf())
                        .with(user(student.getEmail()).roles("STUDENT"))
                        .param("lecturerEmail", lecturerTwo.getEmail()))
                .andExpect(redirectedUrl("/student/reviews"));

        // 2. Request pops up on the lecturer's account page and review requests dashboard.
        mvc.perform(get("/account").with(user(lecturerOne.getEmail()).roles("LECTURER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You have 1 student review request waiting.")));

        mvc.perform(get("/lecturer/reviews").with(user(lecturerOne.getEmail()).roles("LECTURER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aoife Byrne")));

        ProfessorReview firstRequest = reviews.findByLecturerIdAndRatingIsNullOrderByRequestedAtDesc(lecturerOne.getId()).get(0);
        ProfessorReview secondRequest = reviews.findByLecturerIdAndRatingIsNullOrderByRequestedAtDesc(lecturerTwo.getId()).get(0);

        // 3. Another lecturer cannot open or submit someone else's review request.
        mvc.perform(get("/lecturer/reviews/{id}", firstRequest.getId())
                        .with(user(lecturerTwo.getEmail()).roles("LECTURER")))
                .andExpect(status().isForbidden());

        // 4. Reviews over 200 words are rejected cleanly.
        String twoHundredAndOneWords = "good ".repeat(201).trim();
        mvc.perform(post("/lecturer/reviews/{id}", firstRequest.getId()).with(csrf())
                        .with(user(lecturerOne.getEmail()).roles("LECTURER"))
                        .param("rating", "5")
                        .param("comment", twoHundredAndOneWords))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("reviewForm", "comment"))
                .andExpect(content().string(containsString("200 words or fewer")));

        // 5. Both lecturers submit valid star ratings (5 and 4 -> overall average 4.5 / 5).
        mvc.perform(post("/lecturer/reviews/{id}", firstRequest.getId()).with(csrf())
                        .with(user(lecturerOne.getEmail()).roles("LECTURER"))
                        .param("rating", "5")
                        .param("comment", "Aoife produced excellent Java coursework and always helped her lab group."))
                .andExpect(redirectedUrl("/lecturer/reviews"));

        mvc.perform(post("/lecturer/reviews/{id}", secondRequest.getId()).with(csrf())
                        .with(user(lecturerTwo.getEmail()).roles("LECTURER"))
                        .param("rating", "4")
                        .param("comment", "Strong database fundamentals and reliable attendance throughout the semester."))
                .andExpect(redirectedUrl("/lecturer/reviews"));

        // 6. Student applies to an internship and the hiring manager sees 4.5 / 5 + verified lecturer reviews.
        JobApplication application = applications.saveAndFlush(new JobApplication(student, posting));

        mvc.perform(get("/recruiter/postings/{id}/applicants", posting.getId())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("★ 4.5 / 5")))
                .andExpect(content().string(containsString("(2 professor reviews)")));

        mvc.perform(get("/recruiter/applications/{id}", application.getId())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("★ 4.5 / 5")))
                .andExpect(content().string(containsString("Dr. Siobhán Murphy")))
                .andExpect(content().string(containsString("s.murphy@tcd.ie")))
                .andExpect(content().string(containsString("★★★★★ (5/5)")))
                .andExpect(content().string(containsString("Aoife produced excellent Java coursework")))
                .andExpect(content().string(containsString("Prof. Liam Kelly")))
                .andExpect(content().string(containsString("★★★★☆ (4/5)")));
    }

    private StudentDetailsForm details() {
        StudentDetailsForm form = new StudentDetailsForm();
        form.setPhone("+353 871234567");
        form.setLocation("Dublin");
        form.setCollege("Trinity College Dublin");
        form.setCourse("Computer Science");
        form.setGraduationYear(2027);
        return form;
    }
}
