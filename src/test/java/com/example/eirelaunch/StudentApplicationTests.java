package com.example.eirelaunch;

import com.example.eirelaunch.form.StudentDetailsForm;
import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.JobApplication;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.model.StudentProfile;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.JobApplicationRepository;
import com.example.eirelaunch.repository.StudentProfileRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-student-applications-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class StudentApplicationTests {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private InternshipRepository internships;
    @Autowired private StudentProfileRepository profiles;
    @Autowired private JobApplicationRepository applications;

    private AppUser student;
    private AppUser secondStudent;
    private AppUser recruiter;
    private AppUser otherRecruiter;
    private Internship posting;
    private byte[] originalCv;

    @BeforeEach
    void prepareDatabase() {
        applications.deleteAll();
        profiles.deleteAll();
        internships.deleteAll();
        users.deleteAll();
        originalCv = TestCv.pdf("Original CV");
        student = saveStudent("Student One", "student@example.com", originalCv);
        secondStudent = saveStudent("Student Two", "second@example.com", TestCv.pdf("Second CV"));
        recruiter = users.saveAndFlush(new AppUser("Recruiter One", "recruiter@example.com",
                "test-only-hash", Role.RECRUITER));
        otherRecruiter = users.saveAndFlush(new AppUser("Recruiter Two", "other@example.com",
                "test-only-hash", Role.RECRUITER));
        posting = new Internship("Java Internship", "Example Company", "Dublin", "12 weeks", "Learn Java.");
        posting.setRecruiter(recruiter);
        posting = internships.saveAndFlush(posting);
    }

    @Test
    void studentSignUpSavesRelatedProfileAndPrivateCv() throws Exception {
        mvc.perform(studentRegistration().file(TestCv.file("New CV")))
                .andExpect(redirectedUrl("/register"));
        AppUser saved = users.findByEmailIgnoreCase("new@example.com").orElseThrow();
        StudentProfile profile = profiles.findById(saved.getId()).orElseThrow();
        assertThat(profile.getPhone()).isEqualTo("+353 871234567");
        assertThat(profile.getCollege()).isEqualTo("Example College");
        assertThat(profile.getContactEmail()).isEqualTo("new@example.com");
        assertThat(profile.getCvContent()).startsWith("%PDF".getBytes());
    }

    @Test
    void profileUpdateKeepsCurrentCvAndUsesOnlySignedInStudent() throws Exception {
        mvc.perform(profileUpdate().param("userId", secondStudent.getId().toString()))
                .andExpect(redirectedUrl("/student/profile"));
        StudentProfile updated = profiles.findById(student.getId()).orElseThrow();
        assertThat(updated.getFullName()).isEqualTo("Updated Student");
        assertThat(updated.getCvContent()).isEqualTo(originalCv);
        assertThat(profiles.findById(secondStudent.getId()).orElseThrow().getFullName()).isEqualTo("Student Two");
    }

    @Test
    void invalidCvLeavesOldProfileAndCvIntact() throws Exception {
        mvc.perform(profileUpdate().file(new MockMultipartFile("cv", "cv.pdf", "application/pdf", "fake".getBytes())))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("profileForm", "cv"));
        assertThat(profiles.findById(student.getId()).orElseThrow().getCvContent()).isEqualTo(originalCv);
    }

    @Test
    void applyingSavesTheStudentAndPreventsDuplicates() throws Exception {
        mvc.perform(post("/student/applications/{id}", posting.getId()).with(csrf())
                        .with(user(student.getEmail()).roles("STUDENT")))
                .andExpect(redirectedUrl("/internships/" + posting.getId()));
        assertThat(applications.count()).isEqualTo(1);

        mvc.perform(post("/student/applications/{id}", posting.getId()).with(csrf())
                        .with(user(student.getEmail()).roles("STUDENT")))
                .andExpect(status().isConflict()).andExpect(content().string(containsString("already applied")));
        assertThat(applications.count()).isEqualTo(1);
    }

    @Test
    void existingApplicationUsesUpdatedDetailsAndReplacementCv() throws Exception {
        JobApplication application = savedApplication(student);
        byte[] replacement = TestCv.pdf("Updated CV");
        mvc.perform(profileUpdate().file(new MockMultipartFile("cv", "new.pdf", "application/pdf", replacement)))
                .andExpect(redirectedUrl("/student/profile"));

        mvc.perform(get("/recruiter/applications/{id}", application.getId())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Updated Student")))
                .andExpect(content().string(containsString("updated-contact@example.com")));

        mvc.perform(get("/recruiter/applications/{id}/cv", application.getId())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(content().bytes(replacement))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cv.pdf\""));
    }

    @Test
    void otherRecruitersAndStudentsCannotReadApplicantDetailsOrCv() throws Exception {
        JobApplication application = savedApplication(student);
        for (String path : List.of("/recruiter/postings/" + posting.getId() + "/applicants",
                "/recruiter/applications/" + application.getId(),
                "/recruiter/applications/" + application.getId() + "/cv")) {
            mvc.perform(get(path).with(user(otherRecruiter.getEmail()).roles("RECRUITER")))
                    .andExpect(status().isForbidden());
            mvc.perform(get(path).with(user(secondStudent.getEmail()).roles("STUDENT")))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void applicationHistoryPreventsDeletionButStillAllowsClosing() throws Exception {
        savedApplication(student);
        mvc.perform(post("/recruiter/postings/{id}/delete", posting.getId()).with(csrf())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(status().isConflict()).andExpect(content().string(containsString("Close it instead")));

        mvc.perform(post("/recruiter/postings/{id}/close", posting.getId()).with(csrf())
                        .with(user(recruiter.getEmail()).roles("RECRUITER")))
                .andExpect(redirectedUrl("/recruiter/postings"));
        assertThat(internships.findById(posting.getId()).orElseThrow().isClosed()).isTrue();
    }

    private AppUser saveStudent(String name, String email, byte[] cv) {
        AppUser saved = users.saveAndFlush(new AppUser(name, email, "test-only-hash", Role.STUDENT));
        profiles.saveAndFlush(new StudentProfile(saved, saved.getFullName(), saved.getEmail(), details(), cv));
        return saved;
    }

    private JobApplication savedApplication(AppUser applicant) {
        return applications.saveAndFlush(new JobApplication(applicant, posting));
    }

    private StudentDetailsForm details() {
        StudentDetailsForm form = new StudentDetailsForm();
        form.setPhone("+353 871234567");
        form.setLocation("Dublin");
        form.setCollege("Example College");
        form.setCourse("Computing");
        form.setGraduationYear(2028);
        return form;
    }

    private MockMultipartHttpServletRequestBuilder studentRegistration() {
        return multipart("/register").with(csrf()).param("fullName", "New Student")
                .param("email", "new@example.com").param("password", "ExamplePassword!2026")
                .param("role", "STUDENT").param("studentDetails.phone", "+353 871234567")
                .param("studentDetails.location", "Dublin").param("studentDetails.college", "Example College")
                .param("studentDetails.course", "Computing").param("studentDetails.graduationYear", "2028");
    }

    private MockMultipartHttpServletRequestBuilder profileUpdate() {
        return multipart("/student/profile").with(csrf()).with(user(student.getEmail()).roles("STUDENT"))
                .param("fullName", "Updated Student").param("contactEmail", "updated-contact@example.com")
                .param("phone", "+353 871234568").param("location", "Cork").param("college", "Updated College")
                .param("course", "Software Development").param("graduationYear", "2029");
    }
}
