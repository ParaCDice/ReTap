package edu.neumont.rawmilkclub.data;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import edu.neumont.rawmilkclub.model.SavedDeck;

public interface SavedDeckRepository extends MongoRepository<SavedDeck, String> {
    List<SavedDeck> findByOwnerIdOrderByUpdatedAtDesc(String ownerId);

    Optional<SavedDeck> findByIdAndOwnerId(String id, String ownerId);
}