package de.hsos.vs.grouptime.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "polls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Poll {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String title;

    @OneToMany(mappedBy = "poll", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Option> options = new ArrayList<>();

    @Column(nullable = false)
    private UUID ownerId;

    private String description;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public boolean isOwner(UUID userId) {
        return userId != null && userId.equals(this.ownerId);
    }
}