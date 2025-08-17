package de.hsos.vs.grouptime.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.UUID;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId != null) {
            model.addAttribute("uuid", userId);
        }
        return "index";
    }
}