package edu.neumont.rawmilkclub.controller;

import edu.neumont.rawmilkclub.data.CardRepository;
import edu.neumont.rawmilkclub.model.Card;
import edu.neumont.rawmilkclub.services.CardService;
import edu.neumont.rawmilkclub.services.dtos.CardRequest;
import edu.neumont.rawmilkclub.services.dtos.CardResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * GET    /api/cards         200  every card
 * GET    /api/cards/{id}    200 / 404
 * GET    /api/cards/random    200 / 404
 * POST   /api/cards         201 / 400
 * PUT    /api/cards/{id}    200 / 404 / 400
 * DELETE /api/cards/{id}    204 / 404
 */
@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService service;

    public CardController(CardService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CardResponse> create(@Valid @RequestBody CardRequest req) {
        Card card = service.create(req);
        return ResponseEntity.created(URI.create("/cards/" + card.getId()))
                .body(CardResponse.from(card));
    }

    @GetMapping("/{id}")
    public CardResponse get(@PathVariable UUID id) {
        return CardResponse.from(service.get(id));
    }

    @GetMapping
    public List<CardResponse> list(@RequestParam(required = false) String name,
                                   @PageableDefault(size = 50) Pageable pageable) {
        return service.list(name, pageable).stream().map(CardResponse::from).toList();
    }

    @PutMapping("/{id}")
    public CardResponse update(@PathVariable UUID id, @Valid @RequestBody CardRequest req) {
        return CardResponse.from(service.update(id, req));
    }

    @GetMapping("/random")
    public List<CardResponse> get(@RequestParam(defaultValue = "1") int amount, @RequestParam(defaultValue = "true") boolean normal) {
        return (normal ? service.getRandomRegularCards(amount) : service.getRandomCards(amount) ).stream()
                .map(CardResponse::from).toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
