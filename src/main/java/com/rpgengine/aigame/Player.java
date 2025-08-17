package com.rpgengine.aigame;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
public class Player{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String characterClass;
    private int health;
    private int maxHealth;

    @Column(length = 1000)
    private String inventory;

    @OneToOne(mappedBy = "player")
    private GameState gameState;

}