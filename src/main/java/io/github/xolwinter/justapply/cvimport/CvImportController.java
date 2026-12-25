package io.github.xolwinter.justapply.cvimport;

import java.io.IOException;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/cv-imports")
class CvImportController {

    record Text(String text) {
    }

    record Chosen(List<FoundExperience> experiences) {
    }

    private final CvImportService imports;

    CvImportController(CvImportService imports) {
        this.imports = imports;
    }

    @PostMapping
    CvImport start(@RequestBody Text body) {
        return imports.start(body.text());
    }

    @PostMapping("/file")
    CvImport start(@RequestParam MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        return imports.start(CvFile.read(name == null ? "" : name, file.getBytes()));
    }

    @GetMapping
    List<Long> unfinished() {
        return imports.unfinished();
    }

    @GetMapping("/{id}")
    CvImport read(@PathVariable long id) {
        return imports.get(id);
    }

    @PatchMapping("/{id}")
    CvImport edit(@PathVariable long id, @RequestBody Text body) {
        return imports.edit(id, body.text());
    }

    @PostMapping("/{id}/add")
    void add(@PathVariable long id, @RequestBody Chosen chosen) {
        imports.add(id, chosen.experiences());
    }

    @DeleteMapping("/{id}")
    void delete(@PathVariable long id) {
        imports.delete(id);
    }
}
