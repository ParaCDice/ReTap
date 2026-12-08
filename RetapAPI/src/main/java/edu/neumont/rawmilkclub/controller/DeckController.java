
package edu.neumont.rawmilkclub.controller;

import java.util.List;
import java.util.Map;

import edu.neumont.rawmilkclub.data.SavedDeckRepository;
import edu.neumont.rawmilkclub.model.SavedDeck;
import edu.neumont.rawmilkclub.services.DeckImportService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/decks")
public class DeckController {

    private final DeckImportService deckImporter;
    private final SavedDeckRepository decks;

    public DeckController(
            DeckImportService deckImporter,
            SavedDeckRepository decks) {

        this.deckImporter = deckImporter;
        this.decks = decks;
    }

    public record ImportDeckRequest(
            String name,
            String decklist
    ) {}

    @PostMapping("/import")
    public ResponseEntity<?> importDeck(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ImportDeckRequest request) {

        var result = deckImporter.importDeck(
                jwt.getSubject(),
                request.name(),
                request.decklist()
        );

        if (!result.successful()) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("errors", result.errors()));
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result.deck());
    }

    @GetMapping
    public List<SavedDeck> getMyDecks(
            @AuthenticationPrincipal Jwt jwt) {

        return decks.findByOwnerIdOrderByUpdatedAtDesc(
                jwt.getSubject()
        );
    }

    @GetMapping("/{id}")
    public SavedDeck getDeck(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String id) {

        return decks.findByIdAndOwnerId(
                id,
                jwt.getSubject()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Deck not found."
        ));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDeck(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String id) {

        SavedDeck deck = decks.findByIdAndOwnerId(
                id,
                jwt.getSubject()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Deck not found."
        ));

        decks.delete(deck);
    }
}
