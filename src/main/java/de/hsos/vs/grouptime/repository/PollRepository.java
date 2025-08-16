package de.hsos.vs.grouptime.repository;

import de.hsos.vs.grouptime.model.Poll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PollRepository extends JpaRepository<Poll, UUID> {
    List<Poll> getPollsByOwnerId(UUID creatorId);
    List<Poll> getPollsByIdIn(Collection<UUID> ids);
    Optional<Poll> getPollById(UUID id);
}