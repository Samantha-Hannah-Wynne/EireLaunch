package com.example.eirelaunch;

import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Internship;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.repository.InternshipRepository;
import com.example.eirelaunch.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Uses an in-memory H2 database so tests do not touch local saved data
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class EirelaunchApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private UserRepository userRepository;

    private AppUser recruiter;

    @BeforeEach
    void preparePostings() {
        internshipRepository.deleteAll();
        userRepository.deleteAll();

        recruiter = userRepository.saveAndFlush(
                new AppUser("Recruiter Example", "recruiter@company.ie", "test-only-hash", Role.RECRUITER));

        saveRecruiterPosting("Software Engineering Intern", "Kerry Digital", "Dublin",
                "12 weeks", "Build Java and Spring Boot web features with the engineering team.");
        saveRecruiterPosting("QA Automation Test Engineering Intern", "Kerry Digital", "Dublin",
                "6 months", "Write automated integration tests and verify web releases.");
        saveRecruiterPosting("Intern - Software Automation Engineer", "Harbour Cloud", "Cork",
                "12 weeks", "Support cloud deployment scripts and backend services in Cork.");
    }

    private Internship saveRecruiterPosting(String title, String company, String location,
                                            String duration, String description) {
        Internship posting = new Internship(title, company, location, duration, description);
        posting.setRecruiter(recruiter);
        return internshipRepository.saveAndFlush(posting);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void homePageShowsTheProjectName() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("Find internships across Ireland")))
                .andExpect(content().string(containsString("Browse internships")))
                .andExpect(content().string(containsString("Apply in one click")))
                .andExpect(content().string(containsString("Vouch for students")))
                .andExpect(content().string(containsString("Hire with confidence")))
                .andExpect(content().string(containsString("ÉireLaunch – Connecting students with internship opportunities in Ireland.")));
    }

    @Test
    void internshipListShowsOnlyRecruiterPostingsAndUpdatedFooter() throws Exception {
        mockMvc.perform(get("/internships"))
                .andExpect(status().isOk())
                .andExpect(view().name("internships/list"))
                .andExpect(model().attribute("internships", hasSize(3)))
                .andExpect(content().string(containsString("Software Engineering Intern")))
                .andExpect(content().string(containsString("Kerry Digital")))
                .andExpect(content().string(containsString("Cork")))
                .andExpect(content().string(containsString("Connecting students with internship opportunities in Ireland.")))
                .andExpect(content().string(not(containsString("Apple"))))
                .andExpect(content().string(not(containsString("Apply on company website"))));
    }

    @Test
    void internshipDetailsShowRecruiterPostingWithInWebsiteApplicationSection() throws Exception {
        Internship internship = internshipRepository.findAll().get(0);

        mockMvc.perform(get("/internships/{id}", internship.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("internships/details"))
                .andExpect(content().string(containsString(internship.getTitle())))
                .andExpect(content().string(containsString(HtmlUtils.htmlEscape(internship.getDescription()))))
                .andExpect(content().string(containsString("Apply for this internship")))
                .andExpect(content().string(containsString("Log in</a> with a student account to apply.")))
                .andExpect(content().string(not(containsString("Apply on company website"))));
    }

    @Test
    void closedPostingShowsClosedNoticeWithoutSignInPrompt() throws Exception {
        Internship internship = internshipRepository.findAll().get(0);
        internship.setClosed(true);
        internshipRepository.saveAndFlush(internship);
        mockMvc.perform(get("/internships/{id}", internship.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("This posting is closed.")))
                .andExpect(content().string(not(containsString("Log in</a> with a student account to apply."))));
    }

    @Test
    void missingInternshipReturns404() throws Exception {
        mockMvc.perform(get("/internships/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void databaseTextIsEscapedInsteadOfRunningAsHtml() throws Exception {
        Internship internship = saveRecruiterPosting(
                "<script>alert('test')</script>", "Example Company", "Dublin",
                "12 weeks", "A test description.");

        mockMvc.perform(get("/internships/{id}", internship.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>"))));
    }

    @Test
    void keywordSearchIgnoresCaseAndExtraSpaces() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "  sOfTwArE eNgInEeRiNg  "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(1)))
                .andExpect(model().attribute("keyword", "sOfTwArE eNgInEeRiNg"))
                .andExpect(content().string(containsString("Software Engineering Intern")));
    }

    @Test
    void keywordSearchAlsoChecksCompanyNames() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "KERRY DIGITAL"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(2)))
                .andExpect(content().string(containsString("QA Automation Test Engineering Intern")));
    }

    @Test
    void locationFilterIgnoresCaseAndExtraSpaces() throws Exception {
        mockMvc.perform(get("/internships").param("location", "  cOrK  "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(1)))
                .andExpect(model().attribute("location", "cOrK"))
                .andExpect(content().string(containsString("Intern - Software Automation Engineer")));
    }

    @Test
    void keywordAndLocationCanBeUsedTogether() throws Exception {
        mockMvc.perform(get("/internships")
                        .param("keyword", "intern").param("location", "Cork"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(1)))
                .andExpect(content().string(containsString("Intern - Software Automation Engineer")));
    }

    @Test
    void bothFiltersMustMatchTheSameInternship() throws Exception {
        mockMvc.perform(get("/internships")
                        .param("keyword", "QA").param("location", "Cork"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(0)))
                .andExpect(content().string(containsString("No internships found.")));
    }

    @Test
    void blankFiltersStillShowEveryInternship() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "  ").param("location", " "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(3)))
                .andExpect(model().attribute("keyword", ""))
                .andExpect(model().attribute("location", ""));
    }

    @Test
    void percentAndUnderscoreAreSearchedAsNormalCharacters() throws Exception {
        saveRecruiterPosting(
                "100% Quality_Assurance Intern", "Example Company", "Dublin",
                "12 weeks", "A test description.");

        for (String keyword : List.of("%", "_")) {
            mockMvc.perform(get("/internships").param("keyword", keyword))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("internships", hasSize(1)))
                    .andExpect(content().string(containsString("100% Quality_Assurance Intern")));
        }
    }

    @Test
    void sqlLookingSearchTextDoesNotChangeTheQuery() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "' OR 1=1 --"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("internships", hasSize(0)));
    }

    @Test
    void searchTextIsEscapedWhenItIsShownInTheForm() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "<script>alert('test')</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>"))));
    }

    @Test
    void oneHundredCharacterKeywordIsAllowed() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "x".repeat(100)))
                .andExpect(status().isOk());
    }

    @Test
    void oversizedFiltersReturn400() throws Exception {
        mockMvc.perform(get("/internships").param("keyword", "x".repeat(101)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/internships").param("location", "x".repeat(81)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownLocationReturns400() throws Exception {
        mockMvc.perform(get("/internships").param("location", "Not a listed city"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void detailsPageKeepsTheSearchInItsBackLink() throws Exception {
        Internship internship = internshipRepository.findAll().get(0);

        mockMvc.perform(get("/internships/{id}", internship.getId())
                        .param("keyword", "intern").param("location", "Dublin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "href=\"/internships?keyword=intern&amp;location=Dublin\"")));
    }

}
