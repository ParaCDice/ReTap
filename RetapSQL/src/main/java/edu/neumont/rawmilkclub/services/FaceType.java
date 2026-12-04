package edu.neumont.rawmilkclub.services;

import edu.neumont.rawmilkclub.model.CardImages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public enum FaceType {
    FACE_ONE_THUMB, FACE_ONE_GRID, FACE_TWO_THUMB, FACE_TWO_GRID;

    private static final Logger log = LoggerFactory.getLogger(FaceType.class);

    /** Accepts "face-one-thumb" etc. */
    public static FaceType parse(String s) {
        try {
            return valueOf(s.toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown image variant");
        }
    }

    /** The Scryfall source URL stored for this variant (null if the card has none). */
    public String get(CardImages ci) {

        String returnString = switch (this) {
            case FACE_ONE_THUMB -> ci.getFaceOneThumbKey();
            case FACE_ONE_GRID -> ci.getFaceOneGridKey();
            case FACE_TWO_THUMB -> ci.getFaceTwoThumbKey();
            case FACE_TWO_GRID -> ci.getFaceTwoGridKey();
        };

        log.info("""
                get-FaceType-func{
                    "FaceType": "{}"
                    "returnString": "{}"
                }
                """,this,returnString);

        return returnString;
    }

    private String slug() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public String storageKey(UUID cardId) {
        return "cards/" + cardId + "/" + slug() + ".webp";
    }

    public String url(UUID cardId) {
        return "/api/images/" + cardId + "/" + slug();
    }

    public static List<String> localKeys(UUID cardId) {
        return Arrays.stream(values()).map(v -> v.storageKey(cardId)).toList();
    }
}