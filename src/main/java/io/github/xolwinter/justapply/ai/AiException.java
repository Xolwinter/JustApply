package io.github.xolwinter.justapply.ai;

import io.github.xolwinter.justapply.web.UserError;
import org.springframework.http.HttpStatus;

/** The AI could not be reached, or its answer cannot be used. */
public class AiException extends UserError {

    public AiException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }
}
