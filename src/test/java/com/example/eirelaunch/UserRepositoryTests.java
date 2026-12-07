package com.example.eirelaunch;

import com.example.eirelaunch.model.AppUser;
import com.example.eirelaunch.model.Role;
import com.example.eirelaunch.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eirelaunch-user-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class UserRepositoryTests {

    private static final String TEST_PASSWORD_HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void studentAccountCanBeSavedAndLoaded() {
        AppUser saved = userRepository.saveAndFlush(new AppUser(
                "  Test Student  ", "  Student@Example.com  ",
                TEST_PASSWORD_HASH, Role.STUDENT));

        // Clear JPA's cached objects so the next lookup reads the database.
        entityManager.clear();
        AppUser loaded = userRepository.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getId()).isNotNull();
        assertThat(loaded.getFullName()).isEqualTo("Test Student");
        assertThat(loaded.getEmail()).isEqualTo("student@example.com");
        assertThat(loaded.getPasswordHash()).isEqualTo(TEST_PASSWORD_HASH);
        assertThat(loaded.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void recruiterAccountCanBeSavedAndLoaded() {
        AppUser saved = userRepository.saveAndFlush(new AppUser(
                "Test Recruiter", "recruiter@example.com",
                TEST_PASSWORD_HASH, Role.RECRUITER));
        entityManager.clear();

        AppUser loaded = userRepository.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getRole()).isEqualTo(Role.RECRUITER);
        assertThat(loaded.getEmail()).isEqualTo("recruiter@example.com");
    }

    @Test
    void emailLookupIgnoresCapitals() {
        userRepository.saveAndFlush(new AppUser(
                "Test Student", "student@example.com",
                TEST_PASSWORD_HASH, Role.STUDENT));
        entityManager.clear();

        AppUser loaded = userRepository.findByEmailIgnoreCase("STUDENT@EXAMPLE.COM")
                .orElseThrow();

        assertThat(loaded.getEmail()).isEqualTo("student@example.com");
        assertThat(userRepository.existsByEmailIgnoreCase("STUDENT@EXAMPLE.COM")).isTrue();
    }

    @Test
    void missingEmailHasNoAccount() {
        assertThat(userRepository.findByEmailIgnoreCase("missing@example.com")).isEmpty();
        assertThat(userRepository.existsByEmailIgnoreCase("missing@example.com")).isFalse();
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCapitalsAndSpaces() {
        userRepository.saveAndFlush(new AppUser(
                "First Student", "student@example.com",
                TEST_PASSWORD_HASH, Role.STUDENT));

        assertThatThrownBy(() -> userRepository.saveAndFlush(new AppUser(
                "Another Student", "  STUDENT@EXAMPLE.COM  ",
                TEST_PASSWORD_HASH, Role.STUDENT)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void accountCannotBeSavedWithoutARole() {
        assertThatThrownBy(() -> userRepository.saveAndFlush(new AppUser(
                "Test Student", "student@example.com", TEST_PASSWORD_HASH, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
