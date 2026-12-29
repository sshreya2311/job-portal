package com.jobportal.repository;

import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.ScoreStatus;
import com.jobportal.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobAndCandidate(Job job, User candidate);

    @Transactional
    @Modifying
    @Query("update Application a set a.matchScore = :score, a.matchReason = :reason, "
            + "a.scoreStatus = :status where a.id = :id")
    int updateScore(@Param("id") Long id, @Param("score") Integer score,
                    @Param("reason") String reason, @Param("status") ScoreStatus status);

    // Each list loads exactly the relation its response needs, in the same query (no N+1)

    @EntityGraph(attributePaths = "job")
    Page<Application> findByCandidate(User candidate, Pageable pageable);

    @EntityGraph(attributePaths = "candidate")
    Page<Application> findByJob(Job job, Pageable pageable);

    @EntityGraph(attributePaths = "candidate")
    Page<Application> findByJobAndStatus(Job job, ApplicationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.postedBy", "candidate"})
    Optional<Application> findDetailedById(Long id);
}
