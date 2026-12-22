package com.jobportal.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

/** The one JSON shape every error response uses. "errors" appears only for field validation. */
public record ApiError(
        String timestamp,
        int status,
        String error,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> errors) {

    public static ApiError of(int status, String message) {
        return of(status, message, Map.of());
    }

    public static ApiError of(int status, String message, Map<String, String> errors) {
        HttpStatus known = HttpStatus.resolve(status);
        String error = known == null ? "Error" : known.getReasonPhrase();
        return new ApiError(Instant.now().toString(), status, error, message, errors);
    }
}
