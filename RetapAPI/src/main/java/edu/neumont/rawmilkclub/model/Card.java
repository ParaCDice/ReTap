package edu.neumont.rawmilkclub.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "cards", indexes = {
        @Index(name = "idx_cards_name", columnList = "name"),
        @Index(name = "idx_cards_fetched_at", columnList = "fetched_at")
})
public class Card implements Persistable<UUID> {

    @Id
    private UUID id; // assigned from Scryfall

    /** NOT A COLUMN!!!!! this lets Spring Data choose INSERT vs UPDATE without a SELECT */
    @Transient
    private boolean isNew = true;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String layout;

    @Column(nullable = false, length = 1024) //scryfall uris can be long asf!
    private URI scryfallUri;

    @Column(nullable = false)
    private String imageStatus;

    @Column(nullable = false)
    private String setName;

    @Column(name = "set_code", length = 12)
    private String setCode;

    @Column(name = "collector_number", length = 32)
    private String collectorNumber;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "name",       column = @Column(name = "face_one_name", nullable = false)),
            @AttributeOverride(name = "manaCost",   column = @Column(name = "face_one_mana_cost")),
            @AttributeOverride(name = "typeLine",   column = @Column(name = "face_one_type_line")),
            @AttributeOverride(name = "oracleText", column = @Column(name = "face_one_oracle_text", columnDefinition = "text"))
    })
    private CardFace faceOne;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "name",       column = @Column(name = "face_two_name")),
            @AttributeOverride(name = "manaCost",   column = @Column(name = "face_two_mana_cost")),
            @AttributeOverride(name = "typeLine",   column = @Column(name = "face_two_type_line")),
            @AttributeOverride(name = "oracleText", column = @Column(name = "face_two_oracle_text", columnDefinition = "text"))
    })
    private CardFace faceTwo; // null for single-faced cards

    @OneToOne(mappedBy = "card",
            cascade = CascadeType.ALL, orphanRemoval = true)
    private CardImages images;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Transient
    public static final Duration MAX_AGE = Duration.ofDays(1);

    /** Required by JPA; protected so app code has to use the real constructor. */
    protected Card() {
    }

    public Card(UUID id, String name, String layout, URI scryfallUri,
                String imageStatus, String setName, CardFace faceOne) {
        this.id = Objects.requireNonNull(id);
        this.name = name;
        this.layout = layout;
        this.scryfallUri = scryfallUri;
        this.imageStatus = imageStatus;
        this.setName = setName;
        this.faceOne = faceOne;
    }

    @Override
    public UUID getId() { return id; }

    @Override
    public boolean isNew() { return isNew; }

    @PostLoad
    @PostPersist
    void markNotNew() { this.isNew = false; }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (fetchedAt == null) fetchedAt = now;
    }

    public Instant getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(Instant fetchedAt) { this.fetchedAt = fetchedAt; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLayout() { return layout; }
    public void setLayout(String layout) { this.layout = layout; }

    public URI getScryfallUri() { return scryfallUri; }
    public void setScryfallUri(URI scryfallUri) { this.scryfallUri = scryfallUri; }

    public String getImageStatus() { return imageStatus; }
    public void setImageStatus(String imageStatus) { this.imageStatus = imageStatus; }

    public String getSetName() { return setName; }
    public void setSetName(String setName) { this.setName = setName; }

    public String getSetCode() { return setCode; }

    public void setSetCode(String setCode) { this.setCode = setCode; }

    public String getCollectorNumber() { return collectorNumber; }

    public void setCollectorNumber(String collectorNumber) { this.collectorNumber = collectorNumber; }

    public CardFace getFaceOne() { return faceOne; }
    public void setFaceOne(CardFace faceOne) { this.faceOne = faceOne; }

    public CardFace getFaceTwo() { return faceTwo; }
    public void setFaceTwo(CardFace faceTwo) { this.faceTwo = faceTwo; }

    public CardImages getImages() { return images; }

    public void setImages(CardImages images) {
        this.images = images;
        if (images != null) {
            images.setCard(this); // keeps both sides in sync
        }
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Card other && id.equals(other.id));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}