package edu.neumont.rawmilkclub.services.dtos;

import edu.neumont.rawmilkclub.model.CardFace;
import jakarta.validation.constraints.NotBlank;

public record FaceDto(@NotBlank String name, String manaCost, String typeLine, String oracleText) {

    public static FaceDto from(CardFace f) {
        return f == null ? null
                : new FaceDto(f.getName(), f.getManaCost(), f.getTypeLine(), f.getOracleText());
    }

    public CardFace toEntity() {
        return new CardFace(name, manaCost, typeLine, oracleText);
    }
}
