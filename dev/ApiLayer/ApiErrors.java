package ApiLayer;

import ApiLayer.security.LoginThrottle.TooManyAttemptsException;
import DomainLayer.BusinessException;
import DomainLayer.DeliveryException;
import DomainLayer.WeightException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every error has the same form (RFC 9457) with a stable code and the id of the request in the log. */
@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Object> business(BusinessException e) {
        return switch (e.getKind()) {
            case NOT_FOUND -> problem(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
            case CONFLICT -> problem(HttpStatus.CONFLICT, "CONFLICT", e.getMessage());
            case RULE_VIOLATION -> problem(HttpStatus.UNPROCESSABLE_CONTENT, "RULE_VIOLATION", e.getMessage());
        };
    }

    /** The delivery rules of the original system. Their messages are written for the user. */
    @ExceptionHandler({DeliveryException.class, WeightException.class})
    ResponseEntity<Object> deliveryRule(Exception e) {
        return problem(HttpStatus.CONFLICT, "CONFLICT", e.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Object> badCredentials(BadCredentialsException e) {
        return problem(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", e.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Object> unauthenticated(AuthenticationException e) {
        return problem(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please log in");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Object> denied(AccessDeniedException e) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this");
    }

    @ExceptionHandler(TooManyAttemptsException.class)
    ResponseEntity<Object> tooManyAttempts(TooManyAttemptsException e) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> integrity(DataIntegrityViolationException e) {
        log.warn("The database rejected a change: {}", e.getClass().getSimpleName());
        return problem(HttpStatus.CONFLICT, "CONFLICT", "This already exists or is still in use");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<Object> locked(PessimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "CONFLICT", "Somebody else changed this at the same time. Please try again");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception e) {
        log.error("Unexpected error", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong. Please try again");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getAllErrors().forEach(error ->
                fields.putIfAbsent(error instanceof FieldError field ? field.getField() : error.getObjectName(), error.getDefaultMessage()));
        ProblemDetail body = detail(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Please check the highlighted fields");
        body.setProperty("fieldErrors", fields);
        return ResponseEntity.badRequest().body(body);
    }

    /** Errors of Spring MVC itself, such as malformed JSON or an unknown address. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = body instanceof ProblemDetail problem && problem.getDetail() != null ? problem.getDetail() : "The request is not valid";
        return ResponseEntity.status(status).headers(headers)
                .body(detail(status, status.value() == 404 ? "NOT_FOUND" : "BAD_REQUEST", message));
    }

    private static ResponseEntity<Object> problem(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(detail(status, code, message));
    }

    private static ProblemDetail detail(HttpStatusCode status, String code, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setProperty("code", code);
        problem.setProperty("requestId", MDC.get(RequestIdFilter.KEY));
        return problem;
    }
}
