package edu.neumont.rawmilkclub.controller;

import edu.neumont.rawmilkclub.services.CardService;
import edu.neumont.rawmilkclub.services.dtos.ImagesDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final CardService service;

    public ImageController(CardService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public ImagesDto get(@PathVariable UUID id) {
        return ImagesDto.from(service.getImages(id));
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
