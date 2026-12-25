package io.github.xolwinter.justapply;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class JustApplyApplication {

    public static void main(String[] args) throws IOException {
        Files.createDirectories(Path.of("data")); // SQLite creates the file, not its folder
        var context = SpringApplication.run(JustApplyApplication.class, args);
        System.out.println("JustApply is ready: http://localhost:"
                + context.getEnvironment().getProperty("local.server.port"));
    }
}
