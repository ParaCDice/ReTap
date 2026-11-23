package edu.neumont.rawmilkclub.controller;

import edu.neumont.rawmilkclub.data.CardRepository;
import edu.neumont.rawmilkclub.model.Card;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * GET    /api/cards         200  every card
 * GET    /api/cards/{id}    200 / 404
 * POST   /api/cards         201 / 400
 * PUT    /api/cards/{id}    200 / 404 / 400
 * DELETE /api/cards/{id}    204 / 404
 */
@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardRepository cards;

    public CardController(CardRepository cards) {
        this.cards = cards;
    }

    public record CardRequestName(
            @NotBlank(message = "name is required")
            @Size(max = 80, message = "name can be at most 80 characters")
            String name) {
    }

    public record CardRequestID(
            @NotBlank(message = "uuid is required")
            UUID id) {
    }

    @GetMapping
    public List<Card> getAll() {
        return cards.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Card> getOne(@PathVariable UUID id) {
        return ResponseEntity.of(cards.findById(id));
    }

    //TODO: add a valid post mapping so cards can be added!
//    @PostMapping
//    public ResponseEntity<Card> create(@Valid @RequestBody CardRequestName request) {
//        Card created = cards.save(new Card(request.name().trim()));
//        return ResponseEntity.created(URI.create("/api/cards/" + created.getId())).body(created);
//    }

    //TODO: Sometimes cards will have to be updated with relevant information, make sure there are individual/specific put request mappings for each field, or just replace the card entirely.
//    @PutMapping("/{id}")
//    public ResponseEntity<Card> update(@PathVariable UUID id, @Valid @RequestBody CardRequestName request) {
//        return ResponseEntity.of(cards.findById(id).map(card -> {
//            card.setName(request.name().trim());
//            return cards.save(card);
//        }));
//    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable UUID id) {
        if (!cards.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        cards.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
