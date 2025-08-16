package de.hsos.vs.grouptime.controller;

import de.hsos.vs.grouptime.model.Poll;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.model.Vote;
import de.hsos.vs.grouptime.repository.PollRepository;
import de.hsos.vs.grouptime.repository.UserRepository;
import de.hsos.vs.grouptime.repository.VoteRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/polls")
public class VoteController {

    private final PollRepository pollRepository;
    private final VoteRepository voteRepository;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public VoteController(PollRepository pollRepository,
                          VoteRepository voteRepository,
                          UserRepository userRepository) {
        this.pollRepository = pollRepository;
        this.voteRepository = voteRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @PostMapping("/{id}/vote")
    public String submitVote(@PathVariable UUID id,
                             @RequestParam(required = false) List<UUID> optionIds,
                             @RequestParam(required = false) String username,
                             @RequestParam(required = false) String password,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {

        // Poll laden
        Optional<Poll> pollOpt = pollRepository.getPollById(id);
        if (pollOpt.isEmpty()) return "redirect:/dashboard";
        Poll poll = pollOpt.get();

        // Nutzer bestimmen (eingeloggt)
        UUID userId = (UUID) session.getAttribute("uuid");
        String finalUsername = username;
        if (userId != null) {
            Optional<User> userOpt = userRepository.getUserById(userId);
            if (userOpt.isEmpty()) return "redirect:/login";
            finalUsername = userOpt.get().getUsername();
        }

        // Name muss vorhanden sein
        if (finalUsername == null || finalUsername.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Name erforderlich.");
            return "redirect:/polls/" + id;
        }

        // Existierende Stimme laden oder neue anlegen
        Optional<Vote> existing = voteRepository.getVoteByPollIdAndUsername(id, finalUsername);
        Vote vote = existing.orElse(new Vote());

        // Keine Auswahl -> Stimme löschen
        if (optionIds == null || optionIds.isEmpty()) {
            voteRepository.delete(vote);
            redirectAttributes.addFlashAttribute("success", "Deine Stimme wurde entfernt.");
            return "redirect:/polls/" + id;
        }

        // Stimme setzen/aktualisieren
        vote.setPollId(poll.getId());
        vote.setUserId(userId);
        vote.setUsername(finalUsername);
        vote.setSelectedOptionIds(optionIds); // optionIds ist hier != null und nicht leer
        vote.setVotedAt(LocalDateTime.now());

        // Gast: Passwort setzen (einmalig oder wenn neues Passwort übergeben)
        if (userId == null && (vote.getPasswordHash() == null || password != null)) {
            String raw = (password != null) ? password : UUID.randomUUID().toString().substring(0, 6);
            vote.setPasswordHash(passwordEncoder.encode(raw));
            redirectAttributes.addFlashAttribute("success", "Abgestimmt! Merke dir dein Einmalpasswort.");
        }

        // Speichern und zurück zur Ansicht
        voteRepository.save(vote);
        return "redirect:/polls/" + id;
    }
}