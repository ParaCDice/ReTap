package edu.neumont.rawmilkclub.controller;

import jakarta.servlet.ServletException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns errors into a short, readable JSON answer for every controller:
 *   {"error":"text is required"}
 */
@RestControllerAdvice
public class ApiErrors {

    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    /** A @Valid rule failed, e.g. @NotBlank on name. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException problem) {
        String messages = problem.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, messages);
    }

    /** The body wasn't valid JSON, or a field had the wrong type (e.g. "scryfallUri": 5). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException problem) {
        return error(HttpStatus.BAD_REQUEST, "The request body isn't valid JSON for this endpoint");
    }

    /** A path or query value had the wrong type, e.g. /cards/not-a-uuid. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> badParameter(MethodArgumentTypeMismatchException problem) {
        return error(HttpStatus.BAD_REQUEST, "Invalid value for '" + problem.getName() + "'");
    }

    /** Thrown by CardService: 404 not found, 409 conflict, 400 missing id. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException problem) {
        String reason = problem.getReason() != null ? problem.getReason() : "Request failed";
        return error(HttpStatus.valueOf(problem.getStatusCode().value()), reason);
    }

    /** A database constraint failed, e.g. a duplicate scryfallUri. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> constraint(DataIntegrityViolationException problem) {
        log.warn("Data integrity violation", problem);
        return error(HttpStatus.CONFLICT, "That data conflicts with an existing record");
    }

    /** Anything unexpected: log the details, but don't leak them to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> unexpected(Exception problem) {
        log.error("Unhandled exception", problem);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side");
    }

    /** Spring's own web errors: 405 wrong method, 415 bad content type, 400 missing param, etc. */
    @ExceptionHandler({ServletException.class, ErrorResponseException.class})
    public ResponseEntity<Map<String, String>> springError(Exception problem) {
        if (problem instanceof ErrorResponse response) {
            String detail = response.getBody().getDetail();
            return error(HttpStatus.valueOf(response.getStatusCode().value()),
                    detail != null ? detail : "Request failed");
        }
        return error(HttpStatus.BAD_REQUEST, "Request failed");
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}