package com.jobportal.service;

import com.jobportal.dto.RecruiterApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.Role;
import com.jobportal.entity.User;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationWorkflowTest {

    @Mock
    ApplicationRepository applicationRepository;
    @Mock
    JobRepository jobRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    FileStorageService fileStorageService;
    @InjectMocks
    ApplicationService applicationService;

    private final User recruiter = User.builder().id(1L).name("Ravi").email("r@x.com")
            .password("x").role(Role.RECRUITER).build();
    private final User candidate = User.builder().id(2L).name("Asha").email("c@x.com")
            .password("x").role(Role.CANDIDATE).build();
    private final Job job = Job.builder().id(10L).title("Java Intern").company("Acme")
            .description("d").location("Pune").skills("java").minExperience(0).active(true)
            .postedBy(recruiter).build();

    private Application application(ApplicationStatus status) {
        return Application.builder().id(5L).job(job).candidate(candidate)
                .resumePath("abc.pdf").status(status).build();
    }

    private int statusCodeOf(Runnable action) {
        return assertThrows(ResponseStatusException.class, action::run).getStatusCode().value();
    }

    // ---- status updates

    @Test
    void ownerCanShortlistAnAppliedApplication() {
        Application app = application(ApplicationStatus.APPLIED);
        when(applicationRepository.findDetailedById(5L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        RecruiterApplicationResponse response =
                applicationService.updateStatus(5L, ApplicationStatus.SHORTLISTED, "r@x.com");

        assertEquals(ApplicationStatus.SHORTLISTED, response.status());
        assertEquals("Asha", response.candidateName());
    }

    @Test
    void anotherRecruiterCannotChangeStatus() {
        when(applicationRepository.findDetailedById(5L))
                .thenReturn(Optional.of(application(ApplicationStatus.APPLIED)));

        assertEquals(403, statusCodeOf(() ->
                applicationService.updateStatus(5L, ApplicationStatus.SHORTLISTED, "other@x.com")));
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void rejectedApplicationCannotBeReopened() {
        when(applicationRepository.findDetailedById(5L))
                .thenReturn(Optional.of(application(ApplicationStatus.REJECTED)));

        assertEquals(409, statusCodeOf(() ->
                applicationService.updateStatus(5L, ApplicationStatus.SHORTLISTED, "r@x.com")));
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void unknownApplicationIsNotFound() {
        when(applicationRepository.findDetailedById(99L)).thenReturn(Optional.empty());

        assertEquals(404, statusCodeOf(() ->
                applicationService.updateStatus(99L, ApplicationStatus.REJECTED, "r@x.com")));
    }

    // ---- resume download

    @Test
    void candidateCanDownloadOwnResume() {
        Resource file = new ByteArrayResource(new byte[0]);
        when(applicationRepository.findDetailedById(5L))
                .thenReturn(Optional.of(application(ApplicationStatus.APPLIED)));
        when(fileStorageService.load("abc.pdf")).thenReturn(file);

        assertSame(file, applicationService.getResume(5L, "c@x.com"));
    }

    @Test
    void jobOwnerCanDownloadResume() {
        Resource file = new ByteArrayResource(new byte[0]);
        when(applicationRepository.findDetailedById(5L))
                .thenReturn(Optional.of(application(ApplicationStatus.APPLIED)));
        when(fileStorageService.load("abc.pdf")).thenReturn(file);

        assertSame(file, applicationService.getResume(5L, "r@x.com"));
    }

    @Test
    void strangerCannotDownloadResume() {
        when(applicationRepository.findDetailedById(5L))
                .thenReturn(Optional.of(application(ApplicationStatus.APPLIED)));

        assertEquals(403, statusCodeOf(() -> applicationService.getResume(5L, "stranger@x.com")));
        verify(fileStorageService, never()).load(any());
    }

    // ---- recruiter's applicant list

    @Test
    void listingApplicantsOfAnotherRecruitersJobIsForbidden() {
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(job));

        assertEquals(403, statusCodeOf(() ->
                applicationService.listForJob(10L, null, "other@x.com", 0, 10, "appliedAt")));
    }
}
