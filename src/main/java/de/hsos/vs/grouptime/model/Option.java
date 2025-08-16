package de.hsos.vs.grouptime.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Option {

    @Id
    @GeneratedValue
    private UUID id;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @ManyToOne()
    @JoinColumn(name = "poll_id")
    private Poll poll;
}