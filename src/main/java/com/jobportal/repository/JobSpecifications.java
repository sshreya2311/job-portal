package com.jobportal.repository;

import com.jobportal.entity.Job;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the WHERE clause dynamically: only the filters the caller actually supplied are added.
 * Every filter is optional, and they combine with AND.
 */
public final class JobSpecifications {

    private static final char ESC = '!';

    private JobSpecifications() {
    }

    public static Specification<Job> filter(String keyword,
                                            String location,
                                            List<String> skills,
                                            Integer experience) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // public search only ever shows active jobs
            predicates.add(cb.isTrue(root.<Boolean>get("active")));

            if (hasText(keyword)) {
                String pattern = contains(keyword);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), pattern, ESC),
                        cb.like(cb.lower(root.<String>get("company")), pattern, ESC)));
            }

            if (hasText(location)) {
                predicates.add(cb.like(cb.lower(root.<String>get("location")), contains(location), ESC));
            }

            if (skills != null && !skills.isEmpty()) {
                // "Java, Spring" is turned into ",java,spring," so a skill must match a whole token:
                // searching "java" must not match "javascript".
                Expression<String> normalised = cb.concat(
                        cb.concat(",", cb.function("replace", String.class,
                                cb.lower(root.<String>get("skills")), cb.literal(" "), cb.literal(""))),
                        ",");
                for (String skill : skills) {
                    if (hasText(skill)) {
                        String token = escape(skill.trim().toLowerCase().replace(" ", ""));
                        predicates.add(cb.like(normalised, "%," + token + ",%", ESC));
                    }
                }
            }

            if (experience != null) {
                // the candidate has `experience` years: show jobs asking for that much or less
                predicates.add(cb.lessThanOrEqualTo(root.<Integer>get("minExperience"), experience));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String contains(String s) {
        return "%" + escape(s.trim().toLowerCase()) + "%";
    }

    // user input must not be able to inject LIKE wildcards
    private static String escape(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
