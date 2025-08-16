package de.hsos.vs.grouptime.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class VoteMessage {
    private UUID pollId;
    private String username;
    private List<UUID> selectedOptionIds;
}
