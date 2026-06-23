package at.ac.tuwien.sepr.groupphase.backend.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    // Forward all non-API, extension-less routes to index.html so Vue Router handles them.
    // Paths with a dot (e.g. index.html, app.js) are excluded to avoid infinite forward loops.
    @GetMapping(value = {
        "/{p0:[^\\.]*}",
        "/{p0:[^\\.]*}/{p1:[^\\.]*}",
        "/{p0:[^\\.]*}/{p1:[^\\.]*}/{p2:[^\\.]*}",
        "/{p0:[^\\.]*}/{p1:[^\\.]*}/{p2:[^\\.]*}/{p3:[^\\.]*}"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
