package io.github.xolwinter.justapply.web;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Every error leaves the API as a standard problem document with a readable "detail". */
@RestControllerAdvice
class ErrorHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail userError(UserError error) {
        return ProblemDetail.forStatusAndDetail(error.status(), error.getMessage());
    }
}
