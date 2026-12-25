package io.github.xolwinter.justapply.application;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** @param analysis null until the ad has been compared */
public record ApplicationDetails(@JsonUnwrapped JobApplication application, Analysis analysis) {
}
