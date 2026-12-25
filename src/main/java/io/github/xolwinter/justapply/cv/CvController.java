package io.github.xolwinter.justapply.cv;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications/{id}/cv")
class CvController {

    private final CvService cvs;

    CvController(CvService cvs) {
        this.cvs = cvs;
    }

    @GetMapping
    CvView read(@PathVariable long id) {
        return cvs.get(id);
    }

    @PutMapping
    CvView save(@PathVariable long id, @RequestBody Cv content) {
        return cvs.save(id, content);
    }

    @PatchMapping
    CvView restyle(@PathVariable long id, @RequestBody CvService.Look look) {
        return cvs.restyle(id, look);
    }
}
