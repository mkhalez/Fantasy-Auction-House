package org.example.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bids")
public class Bid {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int amount;
    private LocalDateTime timestamp;
    @ManyToOne
    @JoinColumn(
            name = "buyer_id",
            referencedColumnName = "id",
            nullable = false
    )
    private Player buyer;
    @ManyToOne
    @JoinColumn(
            name = "lot_id",
            referencedColumnName = "id",
            nullable = false
    )
    private Lot lot;
}
