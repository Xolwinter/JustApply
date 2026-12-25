package io.github.xolwinter.justapply.application;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * @param analysis   null until the ad has been compared
 * @param site       the website of the job link, empty if unknown
 * @param suggestion what this website asked for last time, null if unknown
 */
public record ApplicationDetails(@JsonUnwrapped JobApplication application, Analysis analysis, String site,
                                 Needs suggestion) {
}
