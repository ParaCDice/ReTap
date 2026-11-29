package edu.neumont.rawmilkclub.services.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.net.URI;
import java.util.UUID;

public record CardRequest(
        UUID id,
        @NotBlank String name,
        @NotBlank String layout,
        @NotNull URI scryfallUri,
        @NotBlank String imageStatus,
        @NotBlank String setName,
        @NotNull @Valid FaceDto faceOne,
        @Valid FaceDto faceTwo,
        @Valid ImagesDto images) {
}