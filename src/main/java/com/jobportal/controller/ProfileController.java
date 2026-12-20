package com.jobportal.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Day 2 test endpoints to prove authentication and roles work.
 * /api/recruiter/ping and /api/candidate/ping can be deleted once real endpoints exist.
 */
@RestController
@RequestMapping("/api")
public class ProfileController {

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        return Map.of(
                "email", authentication.getName(),
                "authorities", authentication.getAuthorities().toString());
    }

    @GetMapping("/recruiter/ping")
    public Map<String, String> recruiterPing() {
        return Map.of("message", "Hello recruiter");
    }

    @GetMapping("/candidate/ping")
    public Map<String, String> candidatePing() {
        return Map.of("message", "Hello candidate");
    }
}
