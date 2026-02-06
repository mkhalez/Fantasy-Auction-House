package org.example.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "lots")
public class Lot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int currentPrice;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expirationDate;

    @OneToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(
            name = "item_id",
            referencedColumnName = "id",
            nullable = false
    )
    private Item item;

    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(
            name = "seller_id",
            referencedColumnName = "id",
            nullable = false
    )
    private Player seller;

    @OneToMany(mappedBy = "lot", cascade = CascadeType.ALL)
    @BatchSize(size = 10)
    private List<Bid> bids;

    @ManyToOne
    @JoinColumn(
            name = "last_buyer_id",
            referencedColumnName = "id"
    )
    private Player currentBuyer;

    public Lot(int id, int currentPrice, LocalDateTime expirationDate, Item item, Player seller, List<Bid> bids, Player currentBuyer) {
        this.id = id;
        this.currentPrice = currentPrice;
        this.expirationDate = expirationDate;
        this.item = item;
        this.seller = seller;
        this.bids = bids;
        this.currentBuyer = currentBuyer;
    }

    public Lot() {}

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(int currentPrice) {
        this.currentPrice = currentPrice;
    }

    public LocalDateTime getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDateTime expirationDate) {
        this.expirationDate = expirationDate;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public Player getSeller() {
        return seller;
    }

    public void setSeller(Player seller) {
        this.seller = seller;
    }

    public List<Bid> getBids() {
        return bids;
    }

    public void setBids(List<Bid> bids) {
        this.bids = bids;
    }

    public Player getCurrentBuyer() {
        return currentBuyer;
    }

    public void setCurrentBuyer(Player currentBuyer) {
        this.currentBuyer = currentBuyer;
    }

    public void addBid(Bid newBid) {
        bids.add(newBid);
    }
}
