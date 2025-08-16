package de.hsos.vs.grouptime.controller;

import de.hsos.vs.grouptime.dto.UserProfileDto;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @GetMapping
    public String showProfile(Model model, HttpSession session) {
        // Nutzer aus Session laden
        User user = loadUserFromSession(session);
        if (user == null) return "redirect:/login";

        // DTO befüllen und an View geben
        UserProfileDto dto = new UserProfileDto(user.getUsername(), user.getEmail(), null, null, null);
        model.addAttribute("userProfileDto", dto);
        return "profile";
    }

    @PostMapping
    public String updateProfile(@ModelAttribute UserProfileDto dto,
                                HttpSession session,
                                Model model) {
        // Nutzer aus Session laden
        User user = loadUserFromSession(session);
        if (user == null) return "redirect:/login";

        // E-Mail prüfen (bereits vergeben?)
        if (!dto.getEmail().equals(user.getEmail()) &&
                userRepository.getUserByEmail(dto.getEmail()).isPresent()) {
            model.addAttribute("error", "Diese E-Mail-Adresse ist bereits vergeben.");
            model.addAttribute("userProfileDto", dto);
            return "profile";
        }

        // Passwort prüfen/ändern (nur wenn altes PW gesetzt)
        if (dto.getOldPassword() != null && !dto.getOldPassword().isBlank()) {
            if (!passwordEncoder.matches(dto.getOldPassword(), user.getPasswordHash())) {
                model.addAttribute("error", "Das alte Passwort ist nicht korrekt.");
                model.addAttribute("userProfileDto", dto);
                return "profile";
            }
            if (!dto.getNewPassword().equals(dto.getRepeatPassword())) {
                model.addAttribute("error", "Die neuen Passwörter stimmen nicht überein.");
                model.addAttribute("userProfileDto", dto);
                return "profile";
            }
            user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        }

        // Username & E-Mail speichern
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        userRepository.save(user);

        // Erfolgsmeldung und aktuelles DTO zurückgeben
        model.addAttribute("success", "Profil wurde erfolgreich aktualisiert.");
        model.addAttribute("userProfileDto", dto);
        return "profile";
    }

    // --- Helper ---

    // UUID aus Session lesen und Nutzer laden
    private User loadUserFromSession(HttpSession session) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId == null) return null;
        Optional<User> userOpt = userRepository.getUserById(userId);
        return userOpt.orElse(null);
    }
}