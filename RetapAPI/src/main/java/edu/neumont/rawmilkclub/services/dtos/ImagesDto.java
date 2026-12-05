package edu.neumont.rawmilkclub.services.dtos;

import edu.neumont.rawmilkclub.model.CardImages;
import jakarta.validation.constraints.NotBlank;

public record ImagesDto(
        @NotBlank String faceOneThumbKey,
        @NotBlank String faceOneGridKey,
        String faceTwoThumbKey,
        String faceTwoGridKey) {

    public static ImagesDto from(CardImages ci) {
        return new ImagesDto(ci.getFaceOneThumbKey(), ci.getFaceOneGridKey(),
                ci.getFaceTwoThumbKey(), ci.getFaceTwoGridKey());
    }

    public CardImages toEntity() {
        return new CardImages(faceOneThumbKey, faceOneGridKey, faceTwoThumbKey, faceTwoGridKey);
    }
}