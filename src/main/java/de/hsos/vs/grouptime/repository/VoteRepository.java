package de.hsos.vs.grouptime.repository;

import de.hsos.vs.grouptime.model.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VoteRepository extends JpaRepository<Vote, UUID> {
    List<Vote> getVotesByPollId(UUID pollId);

    List<Vote> getVotesByUserId(UUID userId);

    Optional<Vote> findByUserIdAndPollId(UUID userId, UUID pollId);

    Optional<Vote> getVoteByPollIdAndUsername(UUID pollId, String username);
    Optional<Vote> getVoteByPollIdAndUserId(UUID pollId, UUID userId);

    List<Vote> findAllByUserId(UUID userId);

    List<Vote> getAllByPollId(UUID pollId);
    List<Vote> findAllByUserIdAndPollId(UUID userId, UUID pollId);

    void deleteByPollId(UUID pollId);
}