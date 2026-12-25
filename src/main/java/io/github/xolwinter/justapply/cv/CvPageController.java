package io.github.xolwinter.justapply.cv;

import io.github.xolwinter.justapply.application.ApplicationRepository;
import io.github.xolwinter.justapply.library.ExperienceRepository;
import io.github.xolwinter.justapply.profile.ProfileRepository;
import io.github.xolwinter.justapply.web.UserError;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** The printable page. The browser turns it into a PDF with real, selectable text. */
@Controller
class CvPageController {

    private final CvService cvs;
    private final ApplicationRepository applications;
    private final ExperienceRepository experiences;
    private final ProfileRepository profiles;

    CvPageController(CvService cvs, ApplicationRepository applications, ExperienceRepository experiences,
                     ProfileRepository profiles) {
        this.cvs = cvs;
        this.applications = applications;
        this.experiences = experiences;
        this.profiles = profiles;
    }

    @GetMapping("/cv/{id}")
    String page(@PathVariable long id, Model model, HttpServletResponse response) {
        CvView cv = cvs.get(id);
        if (cv.content() == null) {
            throw new UserError(HttpStatus.NOT_FOUND, "This CV has not been drafted yet.");
        }
        response.setHeader("Content-Security-Policy", "default-src 'none'; style-src 'self' 'unsafe-inline'");
        model.addAttribute("cv", CvPage.of(applications.get(id), cv, profiles.get(), experiences.all()));
        return "cv";
    }
}
