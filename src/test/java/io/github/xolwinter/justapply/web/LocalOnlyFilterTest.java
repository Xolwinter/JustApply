package io.github.xolwinter.justapply.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.xolwinter.justapply.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

class LocalOnlyFilterTest extends ApiTest {

    @Test
    void refusesOtherHostNames() throws Exception {
        mvc.perform(request(HttpMethod.GET, "http://evil.example/api/profile")).andExpect(status().isForbidden());
    }

    @Test
    void refusesWritesThatDoNotComeFromTheApp() throws Exception {
        mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
