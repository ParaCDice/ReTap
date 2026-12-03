package edu.neumont.rawmilkclub.services.dtos;

import edu.neumont.rawmilkclub.model.CardImages;
import edu.neumont.rawmilkclub.services.FaceType;

import java.util.UUID;

public record CardImageLinks(String faceOneThumb, String faceOneGrid,
                             String faceTwoThumb, String faceTwoGrid) {

    public static CardImageLinks from(UUID cardId, CardImages ci) {
        if (ci == null) return null;
        return new CardImageLinks(
                link(cardId, ci, FaceType.FACE_ONE_THUMB),
                link(cardId, ci, FaceType.FACE_ONE_GRID),
                link(cardId, ci, FaceType.FACE_TWO_THUMB),
                link(cardId, ci, FaceType.FACE_TWO_GRID));
    }

    private static String link(UUID cardId, CardImages ci, FaceType v) {
        return v.get(ci) == null ? null : v.url(cardId);   // single-faced cards get null for face two
    }
}