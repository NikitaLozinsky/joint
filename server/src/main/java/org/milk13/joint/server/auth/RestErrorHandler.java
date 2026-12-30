package org.milk13.joint.server.auth;

import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.server.JointException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns exceptions from REST controllers into the JSON error body {@link ApiError}. */
@RestControllerAdvice
public class RestErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(RestErrorHandler.class);

    @ExceptionHandler(LoginLimits.Limited.class)
    public ResponseEntity<ApiError> handleLimited(LoginLimits.Limited e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", Long.toString(e.retryAfter))
                .body(new ApiError(e.code(), e.getMessage()));
    }

    @ExceptionHandler(JointException.class)
    public ResponseEntity<ApiError> handleJointException(JointException e) {
        return ResponseEntity.status(statusOf(e.code())).body(new ApiError(e.code(), e.getMessage()));
    }

    /** Missing or malformed JSON body. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiError(ErrorCodes.BAD_REQUEST, "The request body must be JSON in the documented format"));
    }

    /** For example a chat id or a limit that is not a number. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ApiError> handleBadParameter(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiError(ErrorCodes.BAD_REQUEST, "Invalid request parameter"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleUnknownPath(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(ErrorCodes.NOT_FOUND, "No such API path"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleWrongMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new ApiError(ErrorCodes.BAD_REQUEST, "HTTP method " + e.getMethod() + " is not supported here"));
    }

    /** Anything unexpected: logged with its stack trace, reported without details. */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiError> handleUnexpected(RuntimeException e) {
        log.error("Unexpected error while handling a REST request", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError(ErrorCodes.INTERNAL_ERROR, "The server could not handle the request"));
    }

    private static HttpStatus statusOf(String code) {
        return switch (code) {
            case ErrorCodes.BAD_REQUEST -> HttpStatus.BAD_REQUEST;
            case ErrorCodes.UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case ErrorCodes.FORBIDDEN, ErrorCodes.REGISTRATION_CLOSED -> HttpStatus.FORBIDDEN;
            case ErrorCodes.NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ErrorCodes.USERNAME_TAKEN, ErrorCodes.LIMIT_REACHED, ErrorCodes.CONFLICT -> HttpStatus.CONFLICT;
            case ErrorCodes.TOO_LARGE -> HttpStatus.CONTENT_TOO_LARGE;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
