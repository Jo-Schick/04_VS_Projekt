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

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    // ---------- Login ----------

    @GetMapping("/login")
    public String loginForm(Model model) {
        model.addAttribute("userLoginDto", new UserLoginDto());
        return "login";
    }

    @PostMapping("/login")
    public String login(@ModelAttribute UserLoginDto dto, HttpSession session, Model model) {
        Optional<User> userOpt = userRepository.getUserByEmail(dto.getEmail());

        if (userOpt.isEmpty() || !passwordEncoder.matches(dto.getPassword(), userOpt.get().getPasswordHash())) {
            model.addAttribute("error", "Login fehlgeschlagen.");
            return "login";
        }

        // Benutzer-ID in Session ablegen
        session.setAttribute("uuid", userOpt.get().getId());
        return "redirect:/dashboard";
    }

    // ---------- Registrierung ----------

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("userRegisterDto", new UserRegisterDto());
        return "register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute UserRegisterDto dto, HttpSession session, Model model) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            model.addAttribute("error", "Passwörter stimmen nicht überein.");
            return "register";
        }

        if (userRepository.getUserByEmail(dto.getEmail()).isPresent()) {
            model.addAttribute("error", "E-Mail bereits vergeben.");
            return "register";
        }

        User user = User.builder()
                .email(dto.getEmail())
                .username(dto.getUsername())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .build();

        userRepository.save(user);

        // Direkt nach Registrierung anmelden
        session.setAttribute("uuid", user.getId());
        return "redirect:/dashboard";
    }

    // ---------- Logout ----------

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}