package io.github.xolwinter.justapply.web;

import org.springframework.http.HttpStatus;

/** A problem to explain to the person using the app. The message is shown as is. */
public class UserError extends RuntimeException {

    private final HttpStatus status;

    public UserError(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static UserError badRequest(String message) {
        return new UserError(HttpStatus.BAD_REQUEST, message);
    }

    public static UserError notFound() {
        return new UserError(HttpStatus.NOT_FOUND, "Not found. It may have been deleted.");
    }

    public HttpStatus status() {
        return status;
    }
}
