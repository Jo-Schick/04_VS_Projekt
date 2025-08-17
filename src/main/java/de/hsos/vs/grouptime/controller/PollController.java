package de.hsos.vs.grouptime.controller;

import de.hsos.vs.grouptime.dto.*;
import de.hsos.vs.grouptime.model.Option;
import de.hsos.vs.grouptime.model.Poll;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.model.Vote;
import de.hsos.vs.grouptime.repository.PollRepository;
import de.hsos.vs.grouptime.repository.UserRepository;
import de.hsos.vs.grouptime.repository.VoteRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/polls")
public class PollController {

    private final PollRepository pollRepository;
    private final UserRepository userRepository;
    private final VoteRepository voteRepository;

    public PollController(PollRepository pollRepository, UserRepository userRepository, VoteRepository voteRepository) {
        this.pollRepository = pollRepository;
        this.userRepository = userRepository;
        this.voteRepository = voteRepository;
    }

    @GetMapping("/create")
    public String showCreateForm(HttpSession session, Model model) {
        User user = loadUserFromSession(session);
        if (user == null) return "redirect:/login";

        if (!model.containsAttribute("pollDto")) {
            model.addAttribute("pollDto", new PollCreateDto());
        }
        model.addAttribute("username", user.getUsername());
        return "create_poll";
    }

    @PostMapping("/create")
    public String createPoll(@ModelAttribute PollCreateDto dto, HttpSession session, Model model) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId == null) return "redirect:/login";

        // Poll-Stammdaten
        Poll poll = Poll.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .ownerId(userId)
                .createdAt(LocalDateTime.now())
                .build();

        // Optionen aus Datum/Zeit-Bereichen erzeugen
        List<Option> options = new ArrayList<>();
        for (DateOptionsDto dateOption : dto.getDateOptions()) {
            for (TimeRangeDto range : dateOption.getTimeRanges()) {
                Option option = new Option();
                option.setStartTime(dateOption.getDate().atTime(range.getStartTime()));
                option.setEndTime(dateOption.getDate().atTime(range.getEndTime()));
                option.setPoll(poll);
                options.add(option);
            }
        }

        if (!options.isEmpty()) {
            poll.setOptions(options);
            pollRepository.save(poll);
            return "redirect:/dashboard";
        } else {
            model.addAttribute("error", "Keine Optionen angelegt!");
            model.addAttribute("pollDto", dto);
            model.addAttribute("username", loadUserFromSession(session).getUsername());
            return "create_poll";
        }
    }

    @GetMapping("/{id}")
    public String viewPoll(@PathVariable UUID id, Model model, HttpSession session) {
        Optional<Poll> pollOpt = pollRepository.getPollById(id);
        if (pollOpt.isEmpty()) return "poll_not_found";
        Poll poll = pollOpt.get();
        model.addAttribute("poll", poll);

        // Optionen nach Datum gruppieren (stabile Reihenfolge)
        List<Option> options = poll.getOptions();
        Map<LocalDate, List<Option>> dateToOptions = options.stream()
                .sorted(Comparator.comparing(Option::getStartTime))
                .collect(Collectors.groupingBy(
                        opt -> opt.getStartTime().toLocalDate(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // Spaltenbeschreibung für die Tabelle
        List<PollTableDto> tableColumns = dateToOptions.entrySet().stream()
                .map(e -> new PollTableDto(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
        model.addAttribute("tableColumns", tableColumns);

        // Flache Options-Liste für die Zeilen
        List<Option> allOptions = tableColumns.stream()
                .flatMap(col -> col.getOptions().stream())
                .collect(Collectors.toList());
        model.addAttribute("allOptions", allOptions);

        // Alle Stimmen der Umfrage
        List<Vote> allVotes = voteRepository.getAllByPollId(poll.getId());
        model.addAttribute("votes", allVotes);

        // Ergebniszähler je Option
        Map<UUID, Long> resultCounts = new LinkedHashMap<>();
        for (Option opt : options) {
            long count = allVotes.stream()
                    .filter(v -> v.getSelectedOptionIds() != null && v.getSelectedOptionIds().contains(opt.getId()))
                    .count();
            resultCounts.put(opt.getId(), count);
        }
        model.addAttribute("resultCounts", resultCounts);

        // eingeloggten Nutzer ermitteln und ggf. eigene Vote-ID bereitstellen
        UUID userId = (UUID) session.getAttribute("uuid");
        String username = null;

        if (userId != null) {
            userRepository.getUserById(userId).ifPresent(user -> {
                model.addAttribute("username", user.getUsername());
                model.addAttribute("owner", poll.isOwner(user.getId()));
            });

            // Mehrfach-Votes desselben Users
            List<Vote> userVotes = voteRepository.findAllByUserIdAndPollId(userId, poll.getId());
            if (!userVotes.isEmpty()) {
                userVotes.sort(Comparator.comparing(Vote::getVotedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
                Vote latest = userVotes.get(0);
                model.addAttribute("myVoteId", latest.getId());

                if (userVotes.size() > 1) {
                    voteRepository.deleteAll(userVotes.subList(1, userVotes.size()));
                }
            }
        }

        // Vorbefüllung der eigenen Stimme
        VoteDto voteDto = new VoteDto();
        if (username != null) {
            voteRepository.getVoteByPollIdAndUsername(poll.getId(), username).ifPresent(vote -> {
                voteDto.setUsername(vote.getUsername());
                voteDto.setOptionIds(vote.getSelectedOptionIds());
            });
        }
        model.addAttribute("voteDto", voteDto);

        return "poll";
    }

    @PostMapping("/{id}/delete")
    @Transactional
    public String deletePoll(@PathVariable UUID id, HttpSession session, RedirectAttributes redirectAttributes) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId == null) return "redirect:/login";

        Optional<Poll> pollOpt = pollRepository.getPollById(id);
        if (pollOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Umfrage nicht gefunden.");
            return "redirect:/dashboard";
        }
        Poll poll = pollOpt.get();

        if (!poll.isOwner(userId)) {
            redirectAttributes.addFlashAttribute("error", "Keine Berechtigung diese Umfrage zu löschen.");
            return "redirect:/dashboard";
        }

        // Reihenfolge: zugehörige Votes entfernen, dann Poll löschen
        voteRepository.deleteByPollId(id);
        pollRepository.deleteById(id);

        redirectAttributes.addFlashAttribute("success", "Umfrage wurde gelöscht.");
        return "redirect:/dashboard";
    }

    private User loadUserFromSession(HttpSession session) {
        UUID userId = (UUID) session.getAttribute("uuid");
        if (userId == null) return null;
        return userRepository.getUserById(userId).orElse(null);
    }
}