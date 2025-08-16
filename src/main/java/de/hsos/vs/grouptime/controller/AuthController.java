package de.hsos.vs.grouptime.controller;

import de.hsos.vs.grouptime.dto.UserLoginDto;
import de.hsos.vs.grouptime.dto.UserRegisterDto;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Optional;

@Controller
@RequestMapping
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    // ---------- Login ----------

    @GetMapping("/login")
    public String loginForm(Model model) {
        // Leeres Formular bereitstellen
        model.addAttribute("userLoginDto", new UserLoginDto());
        return "login";
    }

    @PostMapping("/login")
    public String login(@ModelAttribute UserLoginDto dto, HttpSession session, Model model) {
        // Benutzer anhand E-Mail suchen
        Optional<User> userOpt = userRepository.getUserByEmail(dto.getEmail());

        // Prüfen ob Passwort korrekt ist
        if (userOpt.isEmpty() || !passwordEncoder.matches(dto.getPassword(), userOpt.get().getPasswordHash())) {
            model.addAttribute("error", "Login fehlgeschlagen.");
            log.warn("Login fehlgeschlagen für: {}", dto.getEmail());
            return "login";
        }

        // Benutzer in Session speichern
        session.setAttribute("uuid", userOpt.get().getId());
        return "redirect:/dashboard";
    }

    // ---------- Registrierung ----------

    @GetMapping("/register")
    public String registerForm(Model model) {
        // Leeres Formular bereitstellen
        model.addAttribute("userRegisterDto", new UserRegisterDto());
        return "register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute UserRegisterDto dto, HttpSession session, Model model) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            model.addAttribute("error", "Passwörter stimmen nicht überein.");
            return "register";
        }
        // Prüfen ob E-Mail schon existiert
        if (userRepository.getUserByEmail(dto.getEmail()).isPresent()) {
            model.addAttribute("error", "E-Mail bereits vergeben.");
            return "register";
        }

        // Neuen Benutzer anlegen und Passwort hashen
        User user = User.builder()
                .email(dto.getEmail())
                .username(dto.getUsername())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .build();

        userRepository.save(user);

        // Benutzer direkt einloggen
        session.setAttribute("uuid", user.getId());
        return "redirect:/dashboard";
    }

    // ---------- Logout ----------

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        // Session beenden
        session.invalidate();
        return "redirect:/";
    }
}