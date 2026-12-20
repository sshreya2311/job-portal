package com.jobportal.dto;

import com.jobportal.entity.Role;

public record AuthResponse(String token, String email, Role role) {
}
