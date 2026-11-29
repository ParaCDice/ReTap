package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.CardImages;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CardImagesRepository extends JpaRepository<CardImages, UUID> {
    //doesnt need anything cause JpaRepo has a LOT of automatically generated queries.
}