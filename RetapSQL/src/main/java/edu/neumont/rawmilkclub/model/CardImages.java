package edu.neumont.rawmilkclub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "card_images")
public class CardImages {

    @Id
    private UUID id; // filled in from card.id by @MapsId, Card.java takes card of its own images

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id")
    private Card card;

    @Column(nullable = false)
    private String faceOneThumbKey;

    @Column(nullable = false)
    private String faceOneGridKey;

    private String faceTwoThumbKey; // null for single-faced cards
    private String faceTwoGridKey;

    /** Required by JPA; protected so app code has to use the real constructor. */
    protected CardImages() {
    }

    public CardImages(String faceOneThumbKey, String faceOneGridKey,
                      String faceTwoThumbKey, String faceTwoGridKey) {
        update(faceOneThumbKey, faceOneGridKey, faceTwoThumbKey, faceTwoGridKey);
    }

    /** package-private, only Card.setImages() should call this */
    void setCard(Card card) {
        this.card = card;
    }

    public void update(String faceOneThumbKey, String faceOneGridKey,
                       String faceTwoThumbKey, String faceTwoGridKey) {
        this.faceOneThumbKey = faceOneThumbKey;
        this.faceOneGridKey = faceOneGridKey;
        this.faceTwoThumbKey = faceTwoThumbKey;
        this.faceTwoGridKey = faceTwoGridKey;
    }

    public UUID getId() { return id; }

    public String getFaceOneThumbKey() { return faceOneThumbKey; }
    public String getFaceOneGridKey() { return faceOneGridKey; }
    public String getFaceTwoThumbKey() { return faceTwoThumbKey; }
    public String getFaceTwoGridKey() { return faceTwoGridKey; }
}