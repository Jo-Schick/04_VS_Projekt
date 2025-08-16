package de.hsos.vs.grouptime;

import de.hsos.vs.grouptime.model.Option;
import de.hsos.vs.grouptime.model.Poll;
import de.hsos.vs.grouptime.model.User;
import de.hsos.vs.grouptime.model.Vote;
import de.hsos.vs.grouptime.repository.PollRepository;
import de.hsos.vs.grouptime.repository.UserRepository;
import de.hsos.vs.grouptime.repository.VoteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DummyDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PollRepository pollRepository;
    private final VoteRepository voteRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DummyDataLoader(UserRepository userRepository,
                           PollRepository pollRepository,
                           VoteRepository voteRepository) {
        this.userRepository = userRepository;
        this.pollRepository = pollRepository;
        this.voteRepository = voteRepository;
    }

    @Override
    public void run(String... args) {
        // Nur initial befüllen, wenn noch keine User existieren
        if (userRepository.count() > 0) return;

        // === Nutzer anlegen ===
        User test = userRepository.save(User.builder()
                .email("test@test.de")
                .username("Test")
                .passwordHash(encoder.encode("Test"))
                .build());

        User alice = userRepository.save(User.builder()
                .email("alice@example.com")
                .username("Alice")
                .passwordHash(encoder.encode("Geheim123"))
                .build());

        User bob = userRepository.save(User.builder()
                .email("bob@example.com")
                .username("Bob")
                .passwordHash(encoder.encode("Geheim123"))
                .build());

        // === Hilfsfunktion: Poll mit 2 Tagen x 2 Slots (4 Optionen) erzeugen ===
        Poll pollTest   = createAndSavePollWithOptions("Erste Umfrage", "Umfrage von Test",  test);
        Poll pollAlice  = createAndSavePollWithOptions("Erste Umfrage", "Umfrage von Alice", alice);
        Poll pollBob    = createAndSavePollWithOptions("Erste Umfrage", "Umfrage von Bob",   bob);

        // === Stimmen anlegen ===

        // Bob: nimmt an allen Umfragen teil und wählt immer alle Optionen
        voteRepository.save(Vote.builder()
                .pollId(pollTest.getId())
                .userId(bob.getId())
                .username(bob.getUsername())
                .selectedOptionIds(pollTest.getOptions().stream().map(Option::getId).toList())
                .votedAt(LocalDateTime.now())
                .build());

        voteRepository.save(Vote.builder()
                .pollId(pollAlice.getId())
                .userId(bob.getId())
                .username(bob.getUsername())
                .selectedOptionIds(pollAlice.getOptions().stream().map(Option::getId).toList())
                .votedAt(LocalDateTime.now())
                .build());

        voteRepository.save(Vote.builder()
                .pollId(pollBob.getId())
                .userId(bob.getId())
                .username(bob.getUsername())
                .selectedOptionIds(pollBob.getOptions().stream().map(Option::getId).toList())
                .votedAt(LocalDateTime.now())
                .build());

        // Test: nimmt an Alices Umfrage teil (z. B. erste zwei Optionen)
        var aliceOptionIds = pollAlice.getOptions().stream().map(Option::getId).toList();
        var testChoiceForAlice = aliceOptionIds.subList(0, Math.min(2, aliceOptionIds.size()));

        voteRepository.save(Vote.builder()
                .pollId(pollAlice.getId())
                .userId(test.getId())
                .username(test.getUsername())
                .selectedOptionIds(new ArrayList<>(testChoiceForAlice))
                .votedAt(LocalDateTime.now())
                .build());

        // Gast: nimmt an Alices Umfrage teil, OTP = "Einmal"
        // (Name frei wählbar; keine userId)
        voteRepository.save(Vote.builder()
                .pollId(pollAlice.getId())
                .userId(null)
                .username("Gast-1234")
                .passwordHash(encoder.encode("Einmal"))
                .selectedOptionIds(new ArrayList<>(aliceOptionIds.subList(
                        Math.max(0, aliceOptionIds.size() - 2), aliceOptionIds.size())))
                .votedAt(LocalDateTime.now())
                .build());

        System.out.println("Dummy-Daten erfolgreich eingefügt.");
    }

    /**
     * Erzeugt eine Umfrage "Erste Umfrage" mit Beschreibung, Owner = user,
     * und 4 Optionen: 2 Tage (morgen/übermorgen) mit jeweils 2 Timeslots.
     */
    private Poll createAndSavePollWithOptions(String title, String description, User owner) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime day1 = now.plusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime day2 = now.plusDays(2).withHour(0).withMinute(0).withSecond(0).withNano(0);

        // 2 Slots pro Tag
        Option d1s1 = Option.builder()
                .startTime(day1.withHour(10))
                .endTime(day1.withHour(11))
                .build();
        Option d1s2 = Option.builder()
                .startTime(day1.withHour(14))
                .endTime(day1.withHour(15))
                .build();
        Option d2s1 = Option.builder()
                .startTime(day2.withHour(9))
                .endTime(day2.withHour(10))
                .build();
        Option d2s2 = Option.builder()
                .startTime(day2.withHour(13))
                .endTime(day2.withHour(14))
                .build();

        List<Option> options = List.of(d1s1, d1s2, d2s1, d2s2);

        Poll poll = Poll.builder()
                .title(title)
                .description(description)
                .ownerId(owner.getId())
                .createdAt(LocalDateTime.now())
                .build();

        // Optionen mit Poll verknüpfen (wichtig für JPA) und in Poll setzen
        options.forEach(opt -> opt.setPoll(poll));
        poll.setOptions(new ArrayList<>(options));

        // Cascade.ALL ist an Poll.options aktiv -> pollRepository.save(poll) speichert auch Optionen
        return pollRepository.save(poll);
    }
}