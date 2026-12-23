package edu.sst.campusequipmentlending.exception;

import edu.sst.campusequipmentlending.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Turns every exception into the same JSON error body. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String VALIDATION_FAILED = "Validation failed";

    @ExceptionHandler(LendingDeskProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLendingDeskProfileNotFound(
            LendingDeskProfileNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(EquipmentItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEquipmentItemNotFound(
            EquipmentItemNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateLendingDeskProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateLendingDeskProfileEmail(
            DuplicateLendingDeskProfileEmailException ex, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
    }

    /** A request body that breaks a rule on its DTO. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getFieldErrors().forEach(error -> addError(errors, error.getField(), error.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /**
     * A path variable or query parameter that breaks a rule. For a method with a validated ID and a
     * validated body, Spring reports the body here too, as field errors.
     */
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        if (ex instanceof HandlerMethodValidationException invalid) {
            invalid.getParameterValidationResults().forEach(result -> {
                String parameter = result.getMethodParameter().getParameterName();
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    String name = error instanceof FieldError field ? field.getField() : parameter;
                    addError(errors, name, error.getDefaultMessage());
                }
            });
        } else if (ex instanceof ConstraintViolationException invalid) {
            for (ConstraintViolation<?> violation : invalid.getConstraintViolations()) {
                addError(errors, lastName(violation.getPropertyPath()), violation.getMessage());
            }
        }
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /** Unreadable JSON, a value of the wrong type, or a missing query parameter. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            return respond(HttpStatus.BAD_REQUEST, "Wrong parameter type", request,
                    Map.of(mismatch.getName(), "has an invalid value"));
        }
        if (ex instanceof MissingServletRequestParameterException missing) {
            return respond(HttpStatus.BAD_REQUEST, "Missing required parameter", request,
                    Map.of(missing.getParameterName(), "is required"));
        }
        return respond(HttpStatus.BAD_REQUEST, "Request body is missing or malformed", request, Map.of());
    }

    /**
     * The database refused a value that passed validation, such as text with a NUL character.
     * Duplicate emails do not reach this method: the profile service translates them.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("The database rejected {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.BAD_REQUEST, "The request contains a value that cannot be stored", request, Map.of());
    }

    /** Errors raised by Spring itself keep their own status and headers, for example 405 with Allow. */
    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class, NoResourceFoundException.class,
            ServletRequestBindingException.class, ErrorResponseException.class})
    public ResponseEntity<ErrorResponse> handleFrameworkError(Exception ex, HttpServletRequest request) {
        // Spring's own ErrorResponse interface, which all of the exceptions above implement.
        var error = (org.springframework.web.ErrorResponse) ex;
        return respond(error.getStatusCode(), error.getBody().getDetail(), error.getHeaders(), request, Map.of());
    }

    /** Anything unexpected. The cause is logged here and never sent to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error in {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, String message,
            HttpServletRequest request, Map<String, String> errors) {
        return respond(status, message, HttpHeaders.EMPTY, request, errors);
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, String message,
            HttpHeaders headers, HttpServletRequest request, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }

    /** One field can break two rules. Sorting keeps the combined message the same every time. */
    private static void addError(Map<String, String> errors, String name, String message) {
        errors.merge(name, message, (first, second) -> String.join("; ", List.of(first, second).stream().sorted().toList()));
    }

    /** "findById.id" becomes "id". */
    private static String lastName(Path path) {
        String name = "";
        for (Path.Node node : path) {
            name = node.toString();
        }
        return name;
    }
}
