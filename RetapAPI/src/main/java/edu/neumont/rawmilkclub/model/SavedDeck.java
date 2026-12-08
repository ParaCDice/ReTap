
package edu.neumont.rawmilkclub.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "decks")
public class SavedDeck {

    @Id
    private String id;

    @Indexed
    private String ownerId; 

    private String name;
    private List<DeckEntry> cards = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    public SavedDeck() {
    }

    public SavedDeck(String ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public List<DeckEntry> getCards() {
        return cards;
    }

    public void setName(String name) {
        this.name = name;
        this.updatedAt = Instant.now();
    }

    public void setCards(List<DeckEntry> cards) {
        this.cards = new ArrayList<>(cards);
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public record DeckEntry(
            String cardId,
            String cardName,
            String section
    ) {
    }
}
