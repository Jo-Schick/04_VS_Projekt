package de.hsos.vs.grouptime.handler;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.UUID;

public class PollNotFoundHandler {
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleBadUuid(MethodArgumentTypeMismatchException ex,
                                HttpServletResponse response,
                                Model model) {
        // Trifft nur, wenn das @PathVariable "id" ein UUID sein sollte
        if ("id".equals(ex.getName()) && ex.getRequiredType() == UUID.class) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            model.addAttribute("lookupId", "unbekannt/ungültig");
            model.addAttribute("invalidIdFormat", true);
            return "poll-not-found";
        }
        return "error";
    }
}
