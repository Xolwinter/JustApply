package io.github.xolwinter.justapply;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Runs the whole app against a real SQLite file, emptied before each test. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:target/test.db?foreign_keys=on")
@AutoConfigureMockMvc
public abstract class ApiTest {

    @Autowired protected MockMvc mvc;
    @Autowired protected JsonMapper json;
    @Autowired private JdbcClient jdbc;

    @BeforeEach
    void emptyDatabase() {
        jdbc.sql("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'flyway_%'")
                .query(String.class).list().forEach(table -> jdbc.sql("DELETE FROM " + table).update());
    }

    protected MockHttpServletResponse send(String method, String path, Object body) throws Exception {
        var request = MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path).header("X-JustApply", "1");
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String text ? text : json.writeValueAsString(body));
        }
        var response = mvc.perform(request).andReturn().getResponse();
        response.setCharacterEncoding("UTF-8");
        return response;
    }

    protected JsonNode ok(String method, String path, Object body) throws Exception {
        var response = send(method, path, body);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return json.readTree(response.getContentAsString());
    }

    protected JsonNode get(String path) throws Exception {
        return ok("GET", path, null);
    }
}
