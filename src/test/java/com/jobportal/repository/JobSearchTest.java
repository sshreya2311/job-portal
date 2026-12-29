package com.jobportal.repository;

import com.jobportal.entity.Job;
import com.jobportal.entity.Role;
import com.jobportal.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// @DataJpaTest uses an in-memory H2 database
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class JobSearchTest {

    @Autowired
    JobRepository jobRepository;

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void setUp() {
        User r = userRepository.save(User.builder()
                .name("Ravi")
                .email("r@x.com")
                .password("x")
                .role(Role.RECRUITER)
                .build());

        save(r, "Java Backend Intern", "Acme", "Pune", "java, spring, mysql", 0, true);
        save(r, "React Developer", "Beta", "Remote", "react,javascript", 1, true);
        save(r, "Senior Java Engineer", "Acme", "Pune", "java,kafka", 5, true);
        save(r, "Java Inactive Role", "Acme", "Pune", "java", 0, false);
    }

    private void save(User r, String title, String company,
                      String location, String skills, int exp, boolean active) {

        jobRepository.save(Job.builder()
                .title(title)
                .description("d")
                .company(company)
                .location(location)
                .skills(skills)
                .minExperience(exp)
                .active(active)
                .postedBy(r)
                .build());
    }

    private List<String> titles(String keyword, String location,
                                List<String> skills, Integer exp) {

        return jobRepository.findAll(
                        JobSpecifications.filter(keyword, location, skills, exp),
                        PageRequest.of(0, 10, Sort.by("title")))
                .map(Job::getTitle)
                .getContent();
    }

    @Test
    void noFiltersReturnsOnlyActiveJobs() {
        assertEquals(3, titles(null, null, null, null).size());
    }

    @Test
    void skillMatchesWholeTokenNotSubstring() {
        assertEquals(
                List.of("Java Backend Intern", "Senior Java Engineer"),
                titles(null, null, List.of("java"), null)
        );
    }

    @Test
    void multipleSkillsMustAllMatch() {
        assertEquals(
                List.of("Java Backend Intern"),
                titles(null, null, List.of("java", "spring"), null)
        );
    }

    @Test
    void experienceFilterHidesJobsRequiringMore() {
        assertEquals(
                List.of("Java Backend Intern", "React Developer"),
                titles(null, null, null, 1)
        );
    }

    @Test
    void locationIsCaseInsensitive() {
        assertEquals(2, titles(null, "pUnE", null, null).size());
    }

    @Test
    void keywordSearchesTitleAndCompany() {
        assertEquals(
                List.of("Java Backend Intern"),
                titles("intern", null, null, null)
        );

        assertEquals(
                List.of("React Developer"),
                titles("beta", null, null, null)
        );
    }

    @Test
    void wildcardCharactersAreTreatedAsPlainText() {
        assertEquals(0, titles("%", null, null, null).size());
    }
}
