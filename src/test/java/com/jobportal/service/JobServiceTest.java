package com.jobportal.service;

import com.jobportal.dto.JobRequest;
import com.jobportal.dto.JobResponse;
import com.jobportal.entity.Job;
import com.jobportal.entity.Role;
import com.jobportal.entity.User;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    JobRepository jobRepository;
    @Mock
    UserRepository userRepository;
    @InjectMocks
    JobService jobService;

    private User recruiter(String email) {
        return User.builder().id(1L).name("Ravi").email(email).password("x").role(Role.RECRUITER).build();
    }

    private Job jobOwnedBy(User owner) {
        return Job.builder().id(10L).title("Old").description("d").company("c")
                .location("Pune").skills("java").minExperience(0).active(true).postedBy(owner).build();
    }

    private JobRequest request() {
        JobRequest r = new JobRequest();
        r.setTitle("Java Intern");
        r.setDescription("Build APIs");
        r.setCompany("Acme");
        r.setLocation("Remote");
        r.setSkills("java,spring");
        r.setMinExperience(0);
        return r;
    }

    @Test
    void createAssignsLoggedInRecruiterAsOwner() {
        User owner = recruiter("r@x.com");
        when(userRepository.findByEmail("r@x.com")).thenReturn(Optional.of(owner));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponse response = jobService.create(request(), "r@x.com");

        assertEquals("Java Intern", response.title());
        assertEquals("Ravi", response.postedBy());
        assertTrue(response.active());
    }

    @Test
    void updateByAnotherRecruiterIsForbidden() {
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(jobOwnedBy(recruiter("owner@x.com"))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jobService.update(10L, request(), "intruder@x.com"));

        assertEquals(403, ex.getStatusCode().value());
        verify(jobRepository, never()).save(any());
    }

    @Test
    void updateByOwnerChangesFields() {
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(jobOwnedBy(recruiter("owner@x.com"))));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponse response = jobService.update(10L, request(), "owner@x.com");

        assertEquals("Java Intern", response.title());
        assertEquals("Remote", response.location());
    }

    @Test
    void updateMissingJobIsNotFound() {
        when(jobRepository.findDetailedById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jobService.update(99L, request(), "owner@x.com"));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void deleteIsSoftDelete() {
        Job job = jobOwnedBy(recruiter("owner@x.com"));
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(job));

        jobService.delete(10L, "owner@x.com");

        assertFalse(job.isActive());
        verify(jobRepository).save(job);
    }
}
