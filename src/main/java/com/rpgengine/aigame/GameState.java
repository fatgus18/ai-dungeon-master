package com.rpgengine.aigame;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
public class GameState{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(columnDefinition = "TEXT")
    private String storyHistory;

    @Column(length = 2000)
    private String worldStateSummary;

    private LocalDateTime createdAt;
    private LocalDateTime lastUpdatedAt;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "player_id", referencedColumnName = "id")
    private Player player;
}