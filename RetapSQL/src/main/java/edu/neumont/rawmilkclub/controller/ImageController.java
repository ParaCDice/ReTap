package edu.neumont.rawmilkclub.controller;

import edu.neumont.rawmilkclub.services.CardService;
import edu.neumont.rawmilkclub.services.FaceType;
import edu.neumont.rawmilkclub.services.ImageCacher;
import edu.neumont.rawmilkclub.services.dtos.CardImageLinks;
import edu.neumont.rawmilkclub.services.dtos.ImagesDto;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final CardService service;
    private final ImageCacher imageCacher;

    public ImageController(CardService service, ImageCacher imageCacher) {
        this.service = service;
        this.imageCacher = imageCacher;
    }

    /** downloads from Scryfall on first request, then redirects to our own copy. */
    @GetMapping("/{cardId}/{variant}")
    public ResponseEntity<Void> image(@PathVariable UUID cardId, @PathVariable String variant) {
        String key = imageCacher.ensureLocal(cardId, FaceType.parse(variant));
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create("/images/" + key))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS))
                .build();
    }

    @GetMapping("/{id}")
    public CardImageLinks get(@PathVariable UUID id) {
        return CardImageLinks.from(id, service.getImages(id));
    }

    @PutMapping("/{id}")
    public ImagesDto put(@PathVariable UUID id, @Valid @RequestBody ImagesDto dto) {
        return ImagesDto.from(service.putImages(id, dto));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.deleteImages(id);
    }
}