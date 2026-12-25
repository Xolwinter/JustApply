package io.github.xolwinter.justapply.form;

import io.github.xolwinter.justapply.form.FormService.Form;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications/{id}/form")
class FormController {

    private final FormService forms;

    FormController(FormService forms) {
        this.forms = forms;
    }

    @GetMapping
    Form read(@PathVariable long id) {
        return forms.get(id);
    }

    @PutMapping
    Form save(@PathVariable long id, @RequestBody Form form) {
        return forms.save(id, form);
    }
}
