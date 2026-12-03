package edu.neumont.rawmilkclub.services.dtos;

import edu.neumont.rawmilkclub.model.Card;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

public record CardResponse(
        UUID id, String name, String layout, URI scryfallUri,
        String imageStatus, String setName,
        FaceDto faceOne, FaceDto faceTwo, CardImageLinks images, Instant fetchedAt) {

    public static CardResponse from(Card c) {
        return new CardResponse(c.getId(), c.getName(), c.getLayout(), c.getScryfallUri(),
                c.getImageStatus(), c.getSetName(),
                FaceDto.from(c.getFaceOne()), FaceDto.from(c.getFaceTwo()),
                CardImageLinks.from(c.getId(), c.getImages()), c.getFetchedAt());
    }
}