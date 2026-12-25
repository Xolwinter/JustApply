package io.github.xolwinter.justapply.learn;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class LearnController {

    private final LearnService learning;

    LearnController(LearnService learning) {
        this.learning = learning;
    }

    @GetMapping("/api/applications/{id}/learn")
    LearnView read(@PathVariable long id) {
        return learning.view(id);
    }
}
