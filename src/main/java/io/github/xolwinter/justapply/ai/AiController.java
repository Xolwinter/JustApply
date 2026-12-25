package io.github.xolwinter.justapply.ai;

import static java.util.Objects.requireNonNullElse;

import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
class AiController {

    record Status(boolean ready, String model, String host) {
    }

    private final Map<String, AiStep> steps;
    private final AiClient client;
    private final AiProperties settings;
    private final ProfileRepository profiles;

    AiController(List<AiStep> steps, AiClient client, AiProperties settings, ProfileRepository profiles) {
        this.steps = steps.stream().collect(Collectors.toMap(AiStep::name, Function.identity()));
        this.client = client;
        this.settings = settings;
        this.profiles = profiles;
    }

    @GetMapping("/status")
    Status status() {
        return settings.ready()
                ? new Status(true, settings.model(), URI.create(settings.baseUrl()).getHost())
                : new Status(false, "", "");
    }

    @GetMapping("/{step}/{id}/prompt")
    Map<String, String> prompt(@PathVariable String step, @PathVariable long id) {
        return Map.of("prompt", safePrompt(find(step), id));
    }

    @PostMapping("/{step}/{id}/run")
    Object run(@PathVariable String step, @PathVariable long id) {
        AiStep task = find(step);
        return task.apply(id, client.complete(safePrompt(task, id)));
    }

    @PostMapping("/{step}/{id}/paste")
    Object paste(@PathVariable String step, @PathVariable long id, @RequestBody Map<String, String> body) {
        return find(step).apply(id, requireNonNullElse(body.get("text"), ""));
    }

    private AiStep find(String name) {
        AiStep step = steps.get(name);
        if (step == null) {
            throw UserError.notFound();
        }
        return step;
    }

    /** The only way out for a prompt: names to hide are always replaced here. */
    private String safePrompt(AiStep step, long id) {
        return Redactor.redact(step.prompt(id), profiles.get().hide());
    }
}
