package de.hsos.vs.grouptime.controller;

import de.hsos.vs.grouptime.model.Poll;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.model.Vote;
import de.hsos.vs.grouptime.repository.PollRepository;
import de.hsos.vs.grouptime.repository.UserRepository;
import de.hsos.vs.grouptime.repository.VoteRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final PollRepository pollRepository;
    private final UserRepository userRepository;
    private final VoteRepository voteRepository;

    public DashboardController(PollRepository pollRepository, UserRepository userRepository, VoteRepository voteRepository) {
        this.pollRepository = pollRepository;
        this.userRepository = userRepository;
        this.voteRepository = voteRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = loadUserFromSession(session);
        if (user == null) {
            return "redirect:/login";
        }

        List<Poll> ownPolls = pollRepository.getPollsByOwnerId(user.getId());
        List<Poll> votedPolls = loadVotedPolls(user.getId(), ownPolls);

        model.addAttribute("username", user.getUsername());
        model.addAttribute("polls", ownPolls);
        model.addAttribute("votedPolls", votedPolls);
        return "dashboard";
    }

    // --- Helpers ---

    // Lädt den aktuellen Benutzer aus der Session (oder null falls nicht eingeloggt)
    private User loadUserFromSession(HttpSession session) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId == null) return null;
        Optional<User> userOpt = userRepository.getUserById(userId);
        return userOpt.orElse(null);
    }

    // Lädt alle Umfragen, an denen der User teilgenommen hat (ohne eigene Umfragen)
    private List<Poll> loadVotedPolls(UUID userId, List<Poll> ownPolls) {
        List<Vote> votes = voteRepository.getVotesByUserId(userId);
        Set<UUID> pollIds = votes.stream().map(Vote::getPollId).collect(Collectors.toSet());
        if (pollIds.isEmpty()) return List.of();

        List<Poll> voted = pollRepository.getPollsByIdIn(pollIds);

        // Eigene Umfragen aus der Liste entfernen
        Set<UUID> ownIds = ownPolls.stream().map(Poll::getId).collect(Collectors.toSet());
        voted.removeIf(p -> ownIds.contains(p.getId()));

        return voted;
    }
}