package de.hsos.vs.grouptime.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VoteDto {
    private String username;
    private String password; // für Gäste (optional)
    private List<UUID> optionIds; // gewählte Optionen
}