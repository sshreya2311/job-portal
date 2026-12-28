package com.jobportal.service;

import com.jobportal.dto.ApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.Role;
import com.jobportal.entity.User;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    ApplicationRepository applicationRepository;

    @Mock
    JobRepository jobRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    FileStorageService fileStorageService;

    @Mock
    MatchService matchService;

    @Mock
    PlatformTransactionManager transactionManager;

    @InjectMocks
    ApplicationService applicationService;

    private final User candidate = User.builder()
            .id(2L)
            .name("Asha")
            .email("c@x.com")
            .password("x")
            .role(Role.CANDIDATE)
            .build();

    private final Job job = Job.builder()
            .id(10L)
            .title("Java Intern")
            .company("Acme")
            .description("d")
            .location("Pune")
            .skills("java")
            .minExperience(0)
            .active(true)
            .build();

    private final MockMultipartFile file =
            new MockMultipartFile(
                    "resume",
                    "cv.pdf",
                    "application/pdf",
                    "%PDF-1.4".getBytes()
            );

    private Application savedApplication;

    @BeforeEach
    void setUp() {

        when(transactionManager.getTransaction(any()))
                .thenAnswer(invocation -> new SimpleTransactionStatus());
    }

    private void candidateAndJobExist() {

        when(userRepository.findByEmail("c@x.com"))
                .thenReturn(Optional.of(candidate));

        when(jobRepository.findByIdAndActiveTrue(10L))
                .thenReturn(Optional.of(job));
    }

    @Test
    void successfulApplicationStartsAsApplied() {

        candidateAndJobExist();

        when(applicationRepository.existsByJobAndCandidate(job, candidate))
                .thenReturn(false);

        when(fileStorageService.storePdf(file))
                .thenReturn("abc.pdf");

        when(fileStorageService.getStoredFilePath("abc.pdf"))
                .thenReturn(Path.of("abc.pdf"));

        when(matchService.score(any(Path.class), any(String.class)))
                .thenReturn(new MatchService.MatchResult(
                        85, "Good Java match"));

        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> {

                    Application application = invocation.getArgument(0);

                    if (savedApplication == null) {
                        savedApplication = application;
                        ReflectionTestUtils.setField(
                                savedApplication, "id", 1L);
                    }

                    return application;
                });

        when(applicationRepository.findById(1L))
                .thenAnswer(invocation ->
                        Optional.ofNullable(savedApplication));

        ApplicationResponse response =
                applicationService.apply(10L, file, "c@x.com");

        assertEquals(ApplicationStatus.APPLIED, response.status());
        assertEquals("Java Intern", response.jobTitle());

        verify(matchService).score(any(Path.class), any(String.class));
        verify(applicationRepository, times(2))
                .save(any(Application.class));

        verify(fileStorageService, never()).delete("abc.pdf");
    }

    @Test
    void duplicateApplicationIsConflictAndNothingIsStored() {

        candidateAndJobExist();

        when(applicationRepository.existsByJobAndCandidate(job, candidate))
                .thenReturn(true);

        when(fileStorageService.storePdf(file))
                .thenReturn("abc.pdf");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.apply(10L, file, "c@x.com")
        );

        assertEquals(409, ex.getStatusCode().value());

        verify(fileStorageService).storePdf(file);
        verify(fileStorageService).delete("abc.pdf");

        verify(applicationRepository, never())
                .save(any(Application.class));

        verify(matchService, never())
                .score(any(Path.class), any(String.class));
    }

    @Test
    void missingOrInactiveJobIsNotFound() {

        when(userRepository.findByEmail("c@x.com"))
                .thenReturn(Optional.of(candidate));

        when(jobRepository.findByIdAndActiveTrue(10L))
                .thenReturn(Optional.empty());

        when(fileStorageService.storePdf(file))
                .thenReturn("abc.pdf");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.apply(10L, file, "c@x.com")
        );

        assertEquals(404, ex.getStatusCode().value());

        verify(fileStorageService).delete("abc.pdf");

        verify(applicationRepository, never())
                .save(any(Application.class));

        verify(matchService, never())
                .score(any(Path.class), any(String.class));
    }

    @Test
    void databaseFailureDeletesTheStoredFile() {

        candidateAndJobExist();

        when(applicationRepository.existsByJobAndCandidate(job, candidate))
                .thenReturn(false);

        when(fileStorageService.storePdf(file))
                .thenReturn("abc.pdf");

        when(applicationRepository.save(any(Application.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.apply(10L, file, "c@x.com")
        );

        assertEquals(409, ex.getStatusCode().value());

        verify(fileStorageService).delete("abc.pdf");

        verify(matchService, never())
                .score(any(Path.class), any(String.class));
    }
}
