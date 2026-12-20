package com.jobportal.repository;

import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    // postedBy is LAZY. Each response shows the recruiter's name, so we fetch it in the SAME query
    // with a join. Without this, listing N jobs would fire N extra queries (the N+1 problem).

    @EntityGraph(attributePaths = "postedBy")
    Page<Job> findByActiveTrue(Pageable pageable);

    @EntityGraph(attributePaths = "postedBy")
    Optional<Job> findByIdAndActiveTrue(Long id);

    @EntityGraph(attributePaths = "postedBy")
    Optional<Job> findDetailedById(Long id);

    @EntityGraph(attributePaths = "postedBy")
    Page<Job> findByPostedBy(User recruiter, Pageable pageable);

    // Re-declare the Specification query so the same entity graph applies to dynamic search
    @Override
    @EntityGraph(attributePaths = "postedBy")
    Page<Job> findAll(Specification<Job> spec, Pageable pageable);
}
