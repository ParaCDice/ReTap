package edu.neumont.rawmilkclub.services;

import edu.neumont.rawmilkclub.data.*;
import edu.neumont.rawmilkclub.model.*;
import edu.neumont.rawmilkclub.services.dtos.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CardService {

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

    @Transactional(readOnly = true)
    public Card getRandom() {
        return cards.getRandomCard().orElseThrow(() -> notFound("Card"));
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
        List<String> keys = keysOf(card.getImages());
        cards.delete(card);                 // cascades to card_images
        deleteFilesAfterCommit(keys);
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
        List<String> keys = keysOf(card.getImages());
        card.setImages(null);               // orphanRemoval deletes the row
        cards.save(card);
        deleteFilesAfterCommit(keys);
    }

    private void applyImages(Card card, ImagesDto dto) {
        CardImages existing = card.getImages();
        if (existing == null) {
            card.setImages(dto.toEntity());
            return;
        }
        List<String> oldKeys = keysOf(existing);
        existing.update(dto.faceOneThumbKey(), dto.faceOneGridKey(),
                dto.faceTwoThumbKey(), dto.faceTwoGridKey());
        oldKeys.removeAll(keysOf(existing));   // only files no longer referenced
        deleteFilesAfterCommit(oldKeys);
    }

    private List<String> keysOf(CardImages ci) {
        List<String> keys = new ArrayList<>();
        if (ci == null) return keys;
        for (String k : new String[]{ci.getFaceOneThumbKey(), ci.getFaceOneGridKey(),
                ci.getFaceTwoThumbKey(), ci.getFaceTwoGridKey()}) {
            if (k != null) keys.add(k);
        }
        return keys;
    }
    
    private void deleteFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                keys.forEach(storage::delete);
            }
        });
    }

    private ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}
