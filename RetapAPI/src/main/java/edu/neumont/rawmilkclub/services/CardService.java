package edu.neumont.rawmilkclub.services;

import edu.neumont.rawmilkclub.data.*;
import edu.neumont.rawmilkclub.model.*;
import edu.neumont.rawmilkclub.services.dtos.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class CardService {

    private static final Logger log = LoggerFactory.getLogger(CardService.class);

    private final CardRepository cards;
    private final CardImagesRepository images;
    private final ImageStorage storage;

    public CardService(CardRepository cards, CardImagesRepository images, ImageStorage storage) {
        this.cards = cards;
        this.images = images;
        this.storage = storage;
    }

    @Transactional
    public Card create(CardRequest req) {
        if (req.id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id (Scryfall UUID) is required");
        }
        if (cards.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card already exists");
        }
        Card card = new Card(req.id(), req.name(), req.layout(), req.scryfallUri(),
                req.imageStatus(), req.setName(), req.faceOne().toEntity());
        if (req.faceTwo() != null) card.setFaceTwo(req.faceTwo().toEntity());
        if (req.images() != null) card.setImages(req.images().toEntity());
        return cards.save(card);
    }

    @Transactional(readOnly = true)
    public Card get(UUID id) {
        return cards.findById(id).orElseThrow(() -> notFound("Card"));
    }

    @Transactional
    public List<Card> getRandomCards(int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count must be at least 1");
        }
        List<Card> randomCards = cards.getRandomCards(count);
        if (randomCards.isEmpty()) {
            throw new NoSuchElementException("No cards available");
        }
        return randomCards;
    }

    @Transactional
    public List<Card> getRandomRegularCards(int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count must be at least 1");
        }
        List<Card> randomCards = cards.getRandomRegularCards(count);
        if (randomCards.isEmpty()) {
            throw new NoSuchElementException("No cards available");
        }
        return randomCards;
    }

    @Transactional(readOnly = true)
    public List<Card> list(String name, Pageable pageable) {
        Page<Card> page = (name == null || name.isBlank())
                ? cards.findAll(pageable)
                : cards.findByNameContainingIgnoreCasePageable(name, pageable);
        return page.getContent();
    }

    @Transactional
    public Card update(UUID id, CardRequest req) {
        Card card = cards.findById(id).orElseThrow(() -> notFound("Card"));
        card.setName(req.name());
        card.setLayout(req.layout());
        card.setScryfallUri(req.scryfallUri());
        card.setImageStatus(req.imageStatus());
        card.setSetName(req.setName());
        card.setFaceOne(req.faceOne().toEntity());
        card.setFaceTwo(req.faceTwo() == null ? null : req.faceTwo().toEntity());
        card.setFetchedAt(Instant.now());   // a full PUT counts as a fresh sync
        if (req.images() != null) applyImages(card, req.images());
        return cards.save(card);
    }

    @Transactional
    public void delete(UUID id) {
        Card card = cards.findById(id).orElseThrow(() -> notFound("Card"));
        cards.delete(card);                 // cascades to card_images
        deleteFilesAfterCommit(FaceType.localKeys(id));
    }

    @Transactional(readOnly = true)
    public CardImages getImages(UUID id) {
        return images.findById(id).orElseThrow(() -> notFound("Images"));
    }

    @Transactional
    public CardImages putImages(UUID id, ImagesDto dto) {
        Card card = cards.findById(id).orElseThrow(() -> notFound("Card"));
        applyImages(card, dto);
        return cards.save(card).getImages();
    }

    @Transactional
    public void deleteImages(UUID id) {
        Card card = cards.findById(id).orElseThrow(() -> notFound("Card"));
        if (card.getImages() == null) throw notFound("Images");
        card.setImages(null);
        cards.save(card);
        deleteFilesAfterCommit(FaceType.localKeys(id));
    }

    private void applyImages(Card card, ImagesDto dto) {
        CardImages existing = card.getImages();
        if (existing == null) {
            card.setImages(dto.toEntity());
            return;
        }
        Map<FaceType, String> before = new EnumMap<>(FaceType.class);
        for (FaceType v : FaceType.values()) before.put(v, v.get(existing));

        existing.update(dto.faceOneThumbKey(), dto.faceOneGridKey(),
                dto.faceTwoThumbKey(), dto.faceTwoGridKey());
        List<String> stale = new ArrayList<>();
        for (FaceType v : FaceType.values()) {
            if (!Objects.equals(before.get(v), v.get(existing))) {
                stale.add(v.storageKey(card.getId()));
            }
        }
        deleteFilesAfterCommit(stale);
    }

    private void deleteFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String key : keys) {
                    try {
                        storage.delete(key);
                    } catch (RuntimeException e) {
                        log.warn("Could not delete image file {}", key, e);
                    }
                }
            }
        });
    }

    private ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}